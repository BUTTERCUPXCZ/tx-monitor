//! Keeps the live connection open and passes issue and alert changes to the page.

use std::{
    sync::atomic::{AtomicBool, Ordering},
    time::Duration,
};

use futures_util::StreamExt;
use serde::{Deserialize, Serialize};
use tauri::{AppHandle, Emitter, Manager};
use tokio::{sync::Notify, time::timeout};

use crate::{
    api::ApiClient,
    notify::{self, Notifier},
    settings::SettingsStore,
    token::TokenStore,
};

const RETRY_AFTER: Duration = Duration::from_secs(3);
/// The server sends a sign of life every 15 seconds.
const SILENCE_LIMIT: Duration = Duration::from_secs(45);
const MAX_BUFFER: usize = 1024 * 1024;

#[derive(Default)]
pub struct LiveState {
    connected: AtomicBool,
    restart: Notify,
}

impl LiveState {
    pub fn is_connected(&self) -> bool {
        self.connected.load(Ordering::Relaxed)
    }

    pub fn reconnect(&self) {
        self.restart.notify_one();
    }
}

#[derive(Clone, Debug, Deserialize, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct IssueChange {
    pub kind: String,
    pub issue_id: i64,
    pub title: String,
}

#[derive(Clone, Debug, Deserialize, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct AlertChange {
    pub kind: String,
    pub rule_id: i64,
    pub title: String,
}

/// Issues and alerts share one connection. Their ids have different names.
#[derive(Debug, Deserialize)]
#[serde(untagged)]
enum Change {
    Issue(IssueChange),
    Alert(AlertChange),
}

pub fn reconnect(app: &AppHandle) {
    app.state::<LiveState>().reconnect();
}

pub fn start(app: AppHandle) {
    tauri::async_runtime::spawn(async move {
        let mut notifier = Notifier::default();
        loop {
            let live = app.state::<LiveState>();
            let restarted = tokio::select! {
                () = listen(&app, &mut notifier) => false,
                () = live.restart.notified() => true,
            };
            set_connected(&app, false);
            if restarted {
                continue;
            }
            tokio::select! {
                () = tokio::time::sleep(RETRY_AFTER) => {}
                () = live.restart.notified() => {}
            }
        }
    });
}

/// Returns when the connection cannot be made or ends.
async fn listen(app: &AppHandle, notifier: &mut Notifier) {
    let Ok(Some(token)) = app.state::<TokenStore>().get() else { return };
    let server = app.state::<SettingsStore>().get().server;
    let client = app.state::<ApiClient>();
    let Ok(Ok(answer)) = timeout(SILENCE_LIMIT, client.stream(&server, &token)).await else {
        return;
    };
    set_connected(app, true);
    let mut chunks = answer.bytes_stream();
    let mut lines = Lines::default();
    while let Ok(Some(Ok(chunk))) = timeout(SILENCE_LIMIT, chunks.next()).await {
        for line in lines.add(&chunk) {
            let change = line
                .strip_prefix("data:")
                .and_then(|data| serde_json::from_str::<Change>(data).ok());
            match change {
                Some(Change::Issue(change)) => {
                    let _ = app.emit("issue-changed", &change);
                    notifier.issue_changed(app, &change);
                }
                Some(Change::Alert(change)) => {
                    let _ = app.emit("alert-changed", &change);
                    notify::alert_changed(app, &change);
                }
                None => {}
            }
        }
    }
}

fn set_connected(app: &AppHandle, connected: bool) {
    let before = app.state::<LiveState>().connected.swap(connected, Ordering::Relaxed);
    if before != connected {
        let _ = app.emit("live", connected);
    }
}

/// Joins network chunks into lines. A chunk may end in the middle of a line or a character.
#[derive(Default)]
struct Lines(Vec<u8>);

impl Lines {
    fn add(&mut self, chunk: &[u8]) -> Vec<String> {
        self.0.extend_from_slice(chunk);
        let Some(end) = self.0.iter().rposition(|byte| *byte == b'\n') else {
            if self.0.len() > MAX_BUFFER {
                self.0.clear();
            }
            return Vec::new();
        };
        let complete: Vec<u8> = self.0.drain(..=end).collect();
        String::from_utf8_lossy(&complete).lines().map(str::to_string).collect()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn joins_lines_across_chunks() {
        let mut lines = Lines::default();
        assert!(lines.add("data:\u{20b1}".as_bytes().split_at(6).0).is_empty());
        assert_eq!(lines.add(&[0x82, 0xb1, b'\n', b'x']), ["data:\u{20b1}"]);
        assert_eq!(lines.add(b"y\n\n"), ["xy", ""]);
    }

    #[test]
    fn reads_the_server_format() {
        let text = r#"{"type":"issue.changed","version":1,"kind":"CREATED","issueId":7,"projectId":1,
            "title":"No rate","level":"ERROR","eventCount":1,"at":"2026-12-28T05:00:00Z"}"#;
        let Change::Issue(change) = serde_json::from_str(text).unwrap() else { panic!() };
        assert_eq!((change.kind.as_str(), change.issue_id), ("CREATED", 7));
        assert!(serde_json::from_str::<Change>("{}").is_err());
    }

    #[test]
    fn reads_alerts() {
        let text = r#"{"type":"alert.changed","version":1,"kind":"STARTED","ruleId":3,"projectId":1,
            "title":"Orders is slow","at":"2026-12-28T05:00:00Z"}"#;
        let Change::Alert(change) = serde_json::from_str(text).unwrap() else { panic!() };
        assert_eq!((change.kind.as_str(), change.rule_id), ("STARTED", 3));
    }
}
