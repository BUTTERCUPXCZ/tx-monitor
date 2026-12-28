//! What the page may ask the native side to do.

use serde::Serialize;
use serde_json::Value;
use tauri::{AppHandle, State};

use crate::{
    api::{ApiClient, ApiError},
    live::{self, LiveState},
    settings::{Settings, SettingsStore},
    token::{self, TokenStore},
};

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct Connection {
    has_token: bool,
    live: bool,
}

#[tauri::command]
pub async fn api_request(
    client: State<'_, ApiClient>,
    settings: State<'_, SettingsStore>,
    tokens: State<'_, TokenStore>,
    method: String,
    path: String,
    body: Option<Value>,
) -> Result<Value, ApiError> {
    let token = tokens
        .get()
        .map_err(|e| ApiError::new(0, e))?
        .ok_or_else(|| ApiError::new(401, "No access token is saved"))?;
    client.call(&settings.get().server, &token, &method, &path, body).await
}

#[tauri::command(async)]
pub fn get_connection(
    tokens: State<'_, TokenStore>,
    live: State<'_, LiveState>,
) -> Result<Connection, String> {
    Ok(Connection { has_token: tokens.get()?.is_some(), live: live.is_connected() })
}

/// Saves the token only after the server accepts it.
#[tauri::command]
pub async fn save_token(
    client: State<'_, ApiClient>,
    settings: State<'_, SettingsStore>,
    tokens: State<'_, TokenStore>,
    live: State<'_, LiveState>,
    token: String,
) -> Result<(), ApiError> {
    let token = token.trim();
    if !token::is_well_formed(token) {
        return Err(ApiError::new(400, "A token starts with txt_ and has 64 more characters"));
    }
    client.call(&settings.get().server, token, "GET", "/projects", None).await?;
    tokens.save(token).map_err(|e| ApiError::new(0, e))?;
    live.reconnect();
    Ok(())
}

#[tauri::command(async)]
pub fn forget_token(
    tokens: State<'_, TokenStore>,
    live: State<'_, LiveState>,
) -> Result<(), String> {
    tokens.forget()?;
    live.reconnect();
    Ok(())
}

#[tauri::command]
pub fn get_settings(settings: State<'_, SettingsStore>) -> Settings {
    settings.get()
}

#[tauri::command(async)]
pub fn save_settings(
    app: AppHandle,
    store: State<'_, SettingsStore>,
    settings: Settings,
) -> Result<Settings, String> {
    let checked = settings.check()?;
    let moved = store.get().server != checked.server;
    store.save(checked.clone())?;
    if moved {
        live::reconnect(&app);
    }
    Ok(checked)
}
