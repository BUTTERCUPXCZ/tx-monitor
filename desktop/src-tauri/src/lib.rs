//! The native side of TX Monitor. It holds the sign-in token and talks to the API, so the web page
//! never sees the token.

mod api;
mod commands;
mod live;
mod notify;
mod settings;
mod token;
mod tray;

use tauri::{Manager, WindowEvent};
use tauri_plugin_window_state::StateFlags;

pub fn run() {
    tauri::Builder::default()
        // Must be the first plugin: a second start shows the running app instead.
        .plugin(tauri_plugin_single_instance::init(|app, _, _| tray::show_window(app)))
        // The system title bar stays off: an older saved state would bring it back.
        .plugin(
            tauri_plugin_window_state::Builder::default()
                .with_state_flags(StateFlags::all() & !StateFlags::DECORATIONS)
                .build(),
        )
        .plugin(tauri_plugin_notification::init())
        .plugin(tauri_plugin_clipboard_manager::init())
        .setup(|app| {
            let handle = app.handle();
            app.manage(settings::SettingsStore::load(handle)?);
            app.manage(token::TokenStore::default());
            app.manage(api::ApiClient::new()?);
            app.manage(live::LiveState::default());
            let has_tray = tray::create(handle).is_ok();
            app.manage(tray::HasTray(has_tray));
            live::start(handle.clone());
            Ok(())
        })
        .on_window_event(|window, event| {
            if let WindowEvent::CloseRequested { api, .. } = event {
                let keep_running = window.state::<tray::HasTray>().0
                    && window.state::<settings::SettingsStore>().get().close_to_tray;
                if keep_running && window.hide().is_ok() {
                    api.prevent_close();
                }
            }
        })
        .invoke_handler(tauri::generate_handler![
            commands::api_request,
            commands::get_connection,
            commands::needs_admin,
            commands::create_admin,
            commands::sign_in,
            commands::reset_password,
            commands::sign_out,
            commands::get_settings,
            commands::save_settings,
        ])
        .run(tauri::generate_context!())
        .expect("TX Monitor could not start");
}
