import { useQueryClient } from '@tanstack/react-query'
import { listen } from '@tauri-apps/api/event'
import { useEffect, useState } from 'react'
import { getConnection } from '@/lib/native'

/** Many changes in a short time cause one reload. */
const COLLECT_MS = 300

const SELF_RELOADING = new Set<unknown>(['performance', 'metrics', 'logs', 'ai'])

/** Reloads data when issues or alerts change. Returns whether live updates are connected. */
export function useLive(): boolean {
  const [live, setLive] = useState(false)
  const client = useQueryClient()

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout> | undefined
    const reload = () => {
      timer ??= setTimeout(() => {
        timer = undefined
        // Graphs and logs reload on their own, so many errors at once do not repeat their slower queries.
        void client.invalidateQueries({ predicate: (query) => !SELF_RELOADING.has(query.queryKey[0]) })
      }, COLLECT_MS)
    }
    const stops = [
      listen('issue-changed', reload),
      listen('alert-changed', reload),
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
