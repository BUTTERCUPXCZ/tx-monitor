import { useCallback, useEffect, useState } from 'react'

const STORAGE_KEY = 'theme-choice'

/** Dark by default. Only a theme the user picked is remembered. */
export function useDarkMode() {
  const [dark, setDark] = useState(() => localStorage.getItem(STORAGE_KEY) !== 'light')
  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark)
  }, [dark])
  const choose = useCallback((next: boolean) => {
    localStorage.setItem(STORAGE_KEY, next ? 'dark' : 'light')
    setDark(next)
  }, [])
  return [dark, choose] as const
}
