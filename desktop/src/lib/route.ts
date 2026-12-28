export type Route =
  | { view: 'issues' }
  | { view: 'issue'; id: number }
  | { view: 'performance'; id?: number }
  | { view: 'dashboards' }
  | { view: 'alerts' }
  | { view: 'uptime' }
  | { view: 'ai' }
  | { view: 'logs' }
  | { view: 'traces' }
  | { view: 'trace'; traceId: string }
  | { view: 'projects'; id?: number }
  | { view: 'storage' }
  | { view: 'settings' }

/** Reads an address such as `#/issues/12`. Unknown addresses show the issue list. */
export function parseRoute(hash: string): Route {
  const [view, id] = hash.replace(/^#\/?/, '').split('/')
  const number = id && /^\d{1,15}$/.test(id) ? Number(id) : undefined
  if (view === 'issues' && number !== undefined) return { view: 'issue', id: number }
  if (view === 'performance') return { view: 'performance', id: number }
  if (view === 'dashboards') return { view: 'dashboards' }
  if (view === 'alerts') return { view: 'alerts' }
  if (view === 'uptime') return { view: 'uptime' }
  if (view === 'ai') return { view: 'ai' }
  if (view === 'logs') return { view: 'logs' }
  if (view === 'traces' && id && /^[0-9a-f]{32}$/.test(id)) return { view: 'trace', traceId: id }
  if (view === 'traces') return { view: 'traces' }
  if (view === 'projects') return { view: 'projects', id: number }
  if (view === 'storage') return { view: 'storage' }
  if (view === 'settings') return { view: 'settings' }
  return { view: 'issues' }
}

export function toHash(route: Route): string {
  if (route.view === 'issue') return `#/issues/${route.id}`
  if (route.view === 'trace') return `#/traces/${route.traceId}`
  if ((route.view === 'projects' || route.view === 'performance') && route.id !== undefined) return `#/${route.view}/${route.id}`
  return `#/${route.view}`
}
