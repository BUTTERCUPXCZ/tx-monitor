//! Settings that are not secret, kept in one small JSON file.

use std::{fs, path::PathBuf, sync::Mutex};

use serde::{Deserialize, Serialize};
use tauri::{AppHandle, Manager};
use url::{Host, Url};

#[derive(Clone, Debug, Deserialize, PartialEq, Serialize)]
#[serde(rename_all = "camelCase", default)]
pub struct Settings {
    pub server: String,
    pub notifications: bool,
    pub close_to_tray: bool,
}

impl Default for Settings {
    fn default() -> Self {
        Self {
            server: "http://localhost:8090".into(),
            notifications: true,
            close_to_tray: true,
        }
    }
}

impl Settings {
    /// Plain HTTP would expose the token on a network, so only this computer is allowed for now.
    pub fn check(mut self) -> Result<Self, String> {
        let url = Url::parse(self.server.trim()).map_err(|_| "Enter a full address".to_string())?;
        let local = match url.host() {
            Some(Host::Domain(name)) => name == "localhost",
            Some(Host::Ipv4(ip)) => ip.is_loopback(),
            Some(Host::Ipv6(ip)) => ip.is_loopback(),
            None => false,
        };
        let plain = url.path() == "/" && url.query().is_none() && url.fragment().is_none();
        let anonymous = url.username().is_empty() && url.password().is_none();
        if url.scheme() != "http" || !local || !plain || !anonymous {
            return Err("Use an address on this computer, such as http://localhost:8090".into());
        }
        self.server = url.as_str().trim_end_matches('/').to_string();
        Ok(self)
    }
}

pub struct SettingsStore {
    file: PathBuf,
    current: Mutex<Settings>,
}

impl SettingsStore {
    pub fn load(app: &AppHandle) -> tauri::Result<Self> {
        let folder = app.path().app_config_dir()?;
        fs::create_dir_all(&folder)?;
        let file = folder.join("settings.json");
        // A missing or damaged file falls back to the defaults.
        let current = fs::read_to_string(&file)
            .ok()
            .and_then(|text| serde_json::from_str::<Settings>(&text).ok())
            .and_then(|found| found.check().ok())
            .unwrap_or_default();
        Ok(Self { file, current: Mutex::new(current) })
    }

    pub fn get(&self) -> Settings {
        self.current.lock().expect("settings lock").clone()
    }

    pub fn save(&self, settings: Settings) -> Result<(), String> {
        let text = serde_json::to_string_pretty(&settings).map_err(|e| e.to_string())?;
        fs::write(&self.file, text).map_err(|e| format!("The settings could not be saved: {e}"))?;
        *self.current.lock().expect("settings lock") = settings;
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn check(server: &str) -> Result<String, String> {
        Settings { server: server.into(), ..Settings::default() }.check().map(|s| s.server)
    }

    #[test]
    fn accepts_only_this_computer() {
        assert_eq!(check(" http://localhost:8090/ ").unwrap(), "http://localhost:8090");
        assert!(check("http://127.0.0.1:9000").is_ok());
        assert!(check("http://[::1]:9000").is_ok());
        for bad in [
            "",
            "localhost:8090",
            "http://example.com",
            "http://localhost.example.com",
            "https://localhost:8090",
            "http://localhost:8090/path",
            "http://user:pw@localhost:8090",
        ] {
            assert!(check(bad).is_err(), "{bad}");
        }
    }

    #[test]
    fn missing_fields_use_the_defaults() {
        let found: Settings = serde_json::from_str(r#"{"notifications":false}"#).unwrap();
        assert!(!found.notifications);
        assert!(found.close_to_tray);
    }
}
