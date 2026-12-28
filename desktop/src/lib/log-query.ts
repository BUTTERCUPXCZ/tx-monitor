import type { Range } from './performance'
import type { Log } from './types'

export const LOGS_PER_LOAD = 100

/** Empty texts mean "any". */
export interface LogFilters {
  search: string
  projectId: string
  /** This level and more serious ones. */
  level: string
  range: Range
}

export const DEFAULT_LOG_FILTERS: LogFilters = { search: '', projectId: '', level: '', range: 'DAY' }

export const isLogsNarrowed = ({ search, projectId, level }: LogFilters) => Boolean(search.trim() || projectId || level)

/** `last` is the last log already shown, to load older ones. */
export function logQuery({ search, projectId, level, range }: LogFilters, last?: Log): string {
  const query = new URLSearchParams({ range })
  if (search.trim()) query.set('q', search.trim())
  if (projectId) query.set('projectId', projectId)
  if (level) query.set('level', level)
  if (last) {
    query.set('before', last.loggedAt)
    query.set('beforeId', last.id)
  }
  return query.toString()
}
