//! Desktop notifications for alerts, and for new and reopened issues.

use std::time::{Duration, Instant};

use tauri::{AppHandle, Manager};
use tauri_plugin_notification::NotificationExt;

use crate::{live::{AlertChange, IssueChange}, settings::SettingsStore, tray::MAIN_WINDOW};

/// Many new issues at once must not flood the desktop.
const MIN_GAP: Duration = Duration::from_secs(5);

/// Alerts are rare and important, so they are shown at once and also while the window is active.
pub fn alert_changed(app: &AppHandle, change: &AlertChange) {
    let heading = match change.kind.as_str() {
        "STARTED" => "Alert",
        "ENDED" => "Back to normal",
        _ => return,
    };
    if app.state::<SettingsStore>().get().notifications {
        let _ = app.notification().builder().title(heading).body(&change.title).show();
    }
}

#[derive(Default)]
pub struct Notifier {
    last: Option<Instant>,
    skipped: usize,
}

impl Notifier {
    pub fn issue_changed(&mut self, app: &AppHandle, change: &IssueChange) {
        let heading = match change.kind.as_str() {
            "CREATED" => "New issue",
            "REOPENED" => "Issue is back",
            _ => return,
        };
        let watching = app
            .get_webview_window(MAIN_WINDOW)
            .is_some_and(|window| window.is_focused().unwrap_or(false));
        if watching || !app.state::<SettingsStore>().get().notifications {
            return;
        }
        if let Some(heading) = self.next(heading, Instant::now()) {
            let _ = app.notification().builder().title(heading).body(&change.title).show();
        }
    }

    fn next(&mut self, heading: &str, now: Instant) -> Option<String> {
        if self.last.is_some_and(|last| now.duration_since(last) < MIN_GAP) {
            self.skipped += 1;
            return None;
        }
        self.last = Some(now);
        Some(match std::mem::take(&mut self.skipped) {
            0 => heading.to_string(),
            more => format!("{heading} (and {more} more)"),
        })
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn combines_bursts() {
        let mut notifier = Notifier::default();
        let start = Instant::now();
        assert_eq!(notifier.next("New issue", start).as_deref(), Some("New issue"));
        assert_eq!(notifier.next("New issue", start + Duration::from_secs(1)), None);
        let later = notifier.next("New issue", start + Duration::from_secs(6));
        assert_eq!(later.as_deref(), Some("New issue (and 1 more)"));
    }
}
