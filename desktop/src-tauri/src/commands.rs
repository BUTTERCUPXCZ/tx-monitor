//! What the page may ask the native side to do.

use serde::Serialize;
use serde_json::{Value, json};
use tauri::{AppHandle, Manager, State};

use crate::{
    api::{ApiClient, ApiError},
    live::{self, LiveState},
    settings::{Settings, SettingsStore},
    token::TokenStore,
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
    let token = saved_token(&tokens)?;
    client.call(&settings.get().server, Some(&token), &method, &path, body).await
}

#[tauri::command(async)]
pub fn get_connection(
    tokens: State<'_, TokenStore>,
    live: State<'_, LiveState>,
) -> Result<Connection, String> {
    Ok(Connection { has_token: tokens.get()?.is_some(), live: live.is_connected() })
}

/// Whether the server has no account yet.
#[tauri::command]
pub async fn needs_admin(
    client: State<'_, ApiClient>,
    settings: State<'_, SettingsStore>,
) -> Result<bool, ApiError> {
    let server = settings.get().server;
    let answer = client.call(&server, None, "GET", "/account/setup", None).await?;
    Ok(answer["needsAdmin"].as_bool().unwrap_or(false))
}

/// Without an access token, the one that is already in the keychain is used.
#[tauri::command]
pub async fn create_admin(
    app: AppHandle,
    access_token: Option<String>,
    name: String,
    email: String,
    password: String,
) -> Result<(), ApiError> {
    let token = match access_token {
        Some(token) => token,
        None => saved_token(&app.state::<TokenStore>())?,
    };
    let body = json!({ "accessToken": token, "name": name, "email": email, "password": password });
    enter(&app, "/account/setup", body).await
}

#[tauri::command]
pub async fn sign_in(app: AppHandle, email: String, password: String) -> Result<(), ApiError> {
    enter(&app, "/account/sign-in", json!({ "email": email, "password": password })).await
}

/// For a forgotten password.
#[tauri::command]
pub async fn reset_password(
    app: AppHandle,
    access_token: String,
    email: String,
    password: String,
) -> Result<(), ApiError> {
    let body = json!({ "accessToken": access_token, "email": email, "password": password });
    enter(&app, "/account/reset-password", body).await
}

/// This computer forgets the sign-in even when the server does not answer.
#[tauri::command]
pub async fn sign_out(app: AppHandle) -> Result<(), ApiError> {
    let tokens = app.state::<TokenStore>();
    if let Ok(token) = saved_token(&tokens) {
        let server = app.state::<SettingsStore>().get().server;
        let client = app.state::<ApiClient>();
        let _ = client.call(&server, Some(&token), "POST", "/account/sign-out", None).await;
    }
    tokens.forget().map_err(|e| ApiError::new(0, e))?;
    live::reconnect(&app);
    Ok(())
}

/// Sends the form and keeps the token of the new sign-in.
async fn enter(app: &AppHandle, path: &str, body: Value) -> Result<(), ApiError> {
    let server = app.state::<SettingsStore>().get().server;
    let answer = app.state::<ApiClient>().call(&server, None, "POST", path, Some(body)).await?;
    let token = answer["token"]
        .as_str()
        .ok_or_else(|| ApiError::new(0, "The server sent an answer we cannot read"))?;
    app.state::<TokenStore>().save(token).map_err(|e| ApiError::new(0, e))?;
    live::reconnect(app);
    Ok(())
}

fn saved_token(tokens: &TokenStore) -> Result<String, ApiError> {
    tokens
        .get()
        .map_err(|e| ApiError::new(0, e))?
        .ok_or_else(|| ApiError::new(401, "Please sign in"))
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
