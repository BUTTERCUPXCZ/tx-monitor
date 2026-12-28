import { type IssueFilters, toQuery } from './issue-query'
import { request } from './native'
import type { EventDetail, EventSummary, FilterOptions, Issue, IssueStatus, Page, Platform, Project } from './types'

export const EVENTS_PER_LOAD = 50

export const api = {
  issues: (filters: IssueFilters) => request<Page<Issue>>('GET', `/issues?${toQuery(filters)}`),
  countIssues: async (filters: IssueFilters) => (await request<Page<Issue>>('GET', `/issues?${toQuery({ ...filters, page: 0 }, 1)}`)).total,
  issue: (id: number) => request<Issue>('GET', `/issues/${id}`),
  setStatus: (ids: number[], status: IssueStatus) => request<null>('PATCH', '/issues', { ids, status }),
  events: (issueId: number, before?: number) =>
    request<EventSummary[]>('GET', `/issues/${issueId}/events?limit=${EVENTS_PER_LOAD}${before ? `&before=${before}` : ''}`),
  event: (id: number) => request<EventDetail>('GET', `/events/${id}`),
  related: (id: number) => request<EventSummary[]>('GET', `/events/${id}/related`),
  filters: () => request<FilterOptions>('GET', '/filters'),
  status: () => request<{ failedEvents: number }>('GET', '/status'),
  projects: () => request<Project[]>('GET', '/projects'),
  createProject: (name: string, platform: Platform) => request<Project>('POST', '/projects', { name, platform }),
  updateProject: (id: number, name: string, appPackages: string[]) =>
    request<Project>('PATCH', `/projects/${id}`, { name, appPackages }),
  deleteProject: (id: number) => request<null>('DELETE', `/projects/${id}`),
  addKey: (projectId: number) => request<Project>('POST', `/projects/${projectId}/keys`),
  setKeyActive: (keyId: number, active: boolean) => request<null>('PATCH', `/keys/${keyId}`, { active }),
}
