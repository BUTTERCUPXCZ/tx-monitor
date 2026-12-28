import { getCurrentWindow } from '@tauri-apps/api/window'

/** The app's own window, for the buttons in our title bar. */
export const appWindow = {
  minimize: () => getCurrentWindow().minimize(),
  toggleMaximize: () => getCurrentWindow().toggleMaximize(),
  close: () => getCurrentWindow().close(),
  isMaximized: () => getCurrentWindow().isMaximized(),
  onResized: (listener: () => void) => getCurrentWindow().onResized(listener),
}
