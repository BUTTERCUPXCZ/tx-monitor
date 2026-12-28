import { useSyncExternalStore } from 'react'
import { parseRoute, type Route, toHash } from '@/lib/route'

const subscribe = (onChange: () => void) => {
  window.addEventListener('hashchange', onChange)
  return () => window.removeEventListener('hashchange', onChange)
}

export const navigate = (route: Route) => {
  window.location.hash = toHash(route)
}

export function useRoute(): Route {
  return parseRoute(useSyncExternalStore(subscribe, () => window.location.hash))
}
