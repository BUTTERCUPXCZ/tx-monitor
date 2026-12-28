import { Copy01, Minus, Square, XClose } from '@untitledui/icons'
import { IconButton } from '@/components/base/buttons/icon-button'
import { useMaximized } from '@/hooks/use-maximized'
import { appWindow } from '@/lib/window'

/**
 * Our own title bar in the app's theme. Drag it to move the window, double-click it to maximize.
 * It stays above dialogs and usable while one is open.
 */
export function TitleBar() {
  const maximized = useMaximized()
  return (
    <header data-react-aria-top-layer="true" className="relative z-60 flex h-11 shrink-0 items-center justify-end border-b border-secondary bg-primary px-1.5 select-none">
      <div data-tauri-drag-region className="absolute inset-0 flex items-center px-4">
        <span className="pointer-events-none font-heading text-sm font-semibold text-secondary">TX Monitor</span>
      </div>
      <div role="group" aria-label="Window" className="relative flex items-center gap-0.5">
        <IconButton icon={Minus} label="Minimize" onPress={() => void appWindow.minimize()} />
        <IconButton icon={maximized ? Copy01 : Square} label={maximized ? 'Restore size' : 'Maximize'} onPress={() => void appWindow.toggleMaximize()} />
        <IconButton icon={XClose} label="Close" onPress={() => void appWindow.close()} />
      </div>
    </header>
  )
}
