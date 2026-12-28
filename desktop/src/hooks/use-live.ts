import { useQueryClient } from '@tanstack/react-query'
import { listen } from '@tauri-apps/api/event'
import { useEffect, useState } from 'react'
import { getConnection } from '@/lib/native'

/** Many changes in a short time cause one reload. */
const COLLECT_MS = 300

/** Reloads data when issues change. Returns whether live updates are connected. */
export function useLive(): boolean {
  const [live, setLive] = useState(false)
  const client = useQueryClient()

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout> | undefined
    const reload = () => {
      timer ??= setTimeout(() => {
        timer = undefined
        void client.invalidateQueries()
      }, COLLECT_MS)
    }
    const stops = [
      listen('issue-changed', reload),
      listen<boolean>('live', (event) => {
        setLive(event.payload)
        // Changes may have been missed while disconnected.
        reload()
      }),
    ]
    // The connection may be older than this page.
    void Promise.all(stops)
      .then(getConnection)
      .then((connection) => setLive(connection.live))
      .catch(() => setLive(false))
    return () => {
      clearTimeout(timer)
      stops.forEach((stop) => void stop.then((unlisten) => unlisten()))
    }
  }, [client])

  return live
}
