import { useEffect, useState } from 'react'
import { appWindow } from '@/lib/window'

/** Follows the window, which can also be maximized from the keyboard or by dragging it to the top. */
export function useMaximized(): boolean {
  const [maximized, setMaximized] = useState(false)
  useEffect(() => {
    let active = true
    const read = () => void appWindow.isMaximized().then((value) => active && setMaximized(value))
    read()
    const stop = appWindow.onResized(read)
    return () => {
      active = false
      void stop.then((unlisten) => unlisten())
    }
  }, [])
  return maximized
}
