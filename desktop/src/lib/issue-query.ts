import type { IssueStatus } from './types'

/** Every filter of the issue list. An empty text means "all". */
export interface IssueFilters {
  status: IssueStatus | 'ALL'
  search: string
  projectId: string
  side: string
  level: string
  environment: string
  release: string
  sort: string
  page: number
}

export const PAGE_SIZE = 25

export const DEFAULT_FILTERS: IssueFilters = {
  status: 'OPEN',
  search: '',
  projectId: '',
  side: '',
  level: '',
  environment: '',
  release: '',
  sort: 'LAST_SEEN',
  page: 0,
}

export function toQuery(filters: IssueFilters, size = PAGE_SIZE): string {
  const query = new URLSearchParams()
  const add = (name: string, value: string) => {
    if (value.trim()) query.set(name, value.trim())
  }
  add('status', filters.status === 'ALL' ? '' : filters.status)
  add('q', filters.search)
  add('projectId', filters.projectId)
  add('side', filters.side)
  add('level', filters.level)
  add('environment', filters.environment)
  add('release', filters.release)
  add('sort', filters.sort)
  query.set('page', String(filters.page))
  query.set('size', String(size))
  return query.toString()
}

/** True when anything besides the status tab and the order narrows the list. */
export function isNarrowed(filters: IssueFilters): boolean {
  const { search, projectId, side, level, environment, release } = filters
  return [search, projectId, side, level, environment, release].some((value) => value.trim() !== '')
}
