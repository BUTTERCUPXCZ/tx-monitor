//! The access token, kept in the system keychain.

use std::sync::Mutex;

use keyring::Entry;

const SERVICE: &str = "com.tradexpress.monitor";
const ACCOUNT: &str = "access-token";

/// Remembers the token after the first read, because every keychain read may ask the user.
#[derive(Default)]
pub struct TokenStore(Mutex<Option<String>>);

impl TokenStore {
    pub fn get(&self) -> Result<Option<String>, String> {
        let mut known = self.0.lock().expect("token lock");
        if known.is_none() {
            *known = read()?;
        }
        Ok(known.clone())
    }

    pub fn save(&self, token: &str) -> Result<(), String> {
        entry()?.set_password(token).map_err(describe)?;
        *self.0.lock().expect("token lock") = Some(token.to_string());
        Ok(())
    }

    pub fn forget(&self) -> Result<(), String> {
        match entry()?.delete_credential() {
            Ok(()) | Err(keyring::Error::NoEntry) => {}
            Err(e) => return Err(describe(e)),
        }
        *self.0.lock().expect("token lock") = None;
        Ok(())
    }
}

pub fn is_well_formed(token: &str) -> bool {
    token.strip_prefix("txt_").is_some_and(|rest| {
        rest.len() == 64 && rest.bytes().all(|b| matches!(b, b'0'..=b'9' | b'a'..=b'f'))
    })
}

fn read() -> Result<Option<String>, String> {
    // Development builds may take the token from the environment, for automated checks.
    #[cfg(debug_assertions)]
    if let Ok(token) = std::env::var("TX_MONITOR_DEV_TOKEN") {
        return Ok(Some(token));
    }
    match entry()?.get_password() {
        Ok(token) => Ok(Some(token)),
        Err(keyring::Error::NoEntry) => Ok(None),
        Err(e) => Err(describe(e)),
    }
}

fn entry() -> Result<Entry, String> {
    Entry::new(SERVICE, ACCOUNT).map_err(describe)
}

fn describe(error: keyring::Error) -> String {
    format!("The system keychain is not available: {error}")
}

#[cfg(test)]
mod tests {
    use super::{TokenStore, is_well_formed, read};

    /// Changes the real keychain, so it only runs when asked for in a separate session.
    #[test]
    #[ignore = "needs a separate keychain"]
    fn keeps_the_token_in_the_keychain() {
        let store = TokenStore::default();
        assert_eq!(store.get().unwrap(), None);
        store.save("txt_example").unwrap();
        assert_eq!(read().unwrap().as_deref(), Some("txt_example"));
        store.forget().unwrap();
        assert_eq!(read().unwrap(), None);
        store.forget().unwrap();
    }

    #[test]
    fn checks_the_token_format() {
        assert!(is_well_formed(&format!("txt_{}", "0a".repeat(32))));
        assert!(!is_well_formed("txt_short"));
        assert!(!is_well_formed(&format!("txm_{}", "0a".repeat(32))));
        assert!(!is_well_formed(&format!("txt_{}", "0G".repeat(32))));
    }
}
