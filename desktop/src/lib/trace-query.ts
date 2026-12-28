import type { Range } from './performance'

export const TRACES_PER_LOAD = 50

/** Empty texts mean "any". */
export interface TraceFilters {
  search: string
  projectId: string
  /** Only requests that took at least this many milliseconds. */
  minMs: string
  range: Range
  failedOnly: boolean
  slowestFirst: boolean
}

export const DEFAULT_TRACE_FILTERS: TraceFilters = { search: '', projectId: '', minMs: '', range: 'DAY', failedOnly: false, slowestFirst: false }

export const isTracesNarrowed = ({ search, projectId, minMs, failedOnly }: TraceFilters) => Boolean(search.trim() || projectId || minMs || failedOnly)

/** `offset` is how many are already shown. */
export function traceQuery({ search, projectId, minMs, range, failedOnly, slowestFirst }: TraceFilters, offset = 0): string {
  const query = new URLSearchParams({ range, failedOnly: String(failedOnly), slowestFirst: String(slowestFirst), offset: String(offset) })
  if (search.trim()) query.set('q', search.trim())
  if (projectId) query.set('projectId', projectId)
  if (minMs) query.set('minMs', minMs)
  return query.toString()
}
