import type { Account } from './account'
import type { AppPerformance } from './app-list'
import { type IssueFilters, toQuery } from './issue-query'
import { request } from './native'
import type { Range } from './performance'
import type { Storage } from './storage'
import type {
  AiOverview,
  Alert,
  AlertKind,
  AlertRule,
  Chart,
  Dashboard,
  EventDetail,
  EventSummary,
  FilterOptions,
  Issue,
  IssueStatus,
  Log,
  Metric,
  MetricInfo,
  Page,
  Performance,
  Platform,
  Project,
  RequestSummary,
  Trace,
  TraceSummary,
  TrafficKind,
  Uptime,
  UptimeCheck,
} from './types'

export const EVENTS_PER_LOAD = 50

export const api = {
  account: () => request<Account>('GET', '/account'),
  changePassword: (currentPassword: string, newPassword: string) => request<null>('POST', '/account/password', { currentPassword, newPassword }),
  issues: (filters: IssueFilters) => request<Page<Issue>>('GET', `/issues?${toQuery(filters)}`),
  countIssues: async (filters: IssueFilters) => (await request<Page<Issue>>('GET', `/issues?${toQuery({ ...filters, page: 0 }, 1)}`)).total,
  issue: (id: number) => request<Issue>('GET', `/issues/${id}`),
  setStatus: (ids: number[], status: IssueStatus) => request<null>('PATCH', '/issues', { ids, status }),
  events: (issueId: number, before?: number) =>
    request<EventSummary[]>('GET', `/issues/${issueId}/events?limit=${EVENTS_PER_LOAD}${before ? `&before=${before}` : ''}`),
  event: (id: number) => request<EventDetail>('GET', `/events/${id}`),
  related: (id: number) => request<EventSummary[]>('GET', `/events/${id}/related`),
  apps: (range: Range) => request<AppPerformance[]>('GET', `/performance/apps?range=${range}`),

  performance: (projectId: number, kind: TrafficKind, range: Range) =>
    request<Performance>('GET', `/performance?projectId=${projectId}&kind=${kind}&range=${range}`),
  /** The query comes from requestQuery. */
  requests: (query: string) => request<RequestSummary[]>('GET', `/performance/requests?${query}`),
  traces: (query: string) => request<TraceSummary[]>('GET', `/traces?${query}`),
  trace: (traceId: string) => request<Trace>('GET', `/traces/${traceId}`),
  /** The query comes from logQuery. */
  logs: (query: string) => request<Log[]>('GET', `/logs?${query}`),
  /** Logs of one request, oldest first. */
  requestLogs: async (traceId: string) => (await request<Log[]>('GET', `/logs?range=WEEK&traceId=${traceId}`)).reverse(),
  metricNames: (projectId: number) => request<MetricInfo[]>('GET', `/metrics/names?projectId=${projectId}`),
  metric: (projectId: number, metric: string, range: Range) =>
    request<Metric>('GET', `/metrics?${new URLSearchParams({ projectId: String(projectId), metric, range })}`),
  dashboards: () => request<Dashboard[]>('GET', '/dashboards'),
  createDashboard: (name: string, charts: Chart[]) => request<Dashboard>('POST', '/dashboards', { name, charts }),
  updateDashboard: ({ id, name, charts }: Dashboard) => request<Dashboard>('PATCH', `/dashboards/${id}`, { name, charts }),
  deleteDashboard: (id: number) => request<null>('DELETE', `/dashboards/${id}`),
  alertRules: () => request<AlertRule[]>('GET', '/alert-rules'),
  createAlertRule: (projectId: number, kind: AlertKind, threshold: number) =>
    request<null>('POST', '/alert-rules', { projectId, kind, threshold }),
  updateAlertRule: ({ id, threshold, active }: Pick<AlertRule, 'id' | 'threshold' | 'active'>) =>
    request<null>('PATCH', `/alert-rules/${id}`, { threshold, active }),
  deleteAlertRule: (id: number) => request<null>('DELETE', `/alert-rules/${id}`),
  /** The newest 50. */
  alerts: () => request<Alert[]>('GET', '/alerts'),
  uptime: (range: Range) => request<Uptime[]>('GET', `/uptime?range=${range}`),
  createCheck: (projectId: number, name: string, url: string) => request<null>('POST', '/uptime', { projectId, name, url }),
  updateCheck: ({ id, name, url, active }: Pick<UptimeCheck, 'id' | 'name' | 'url' | 'active'>) =>
    request<null>('PATCH', `/uptime/${id}`, { name, url, active }),
  deleteCheck: (id: number) => request<null>('DELETE', `/uptime/${id}`),
  /** Without a project, all apps count. */
  ai: (projectId: number | null, range: Range) =>
    request<AiOverview>('GET', `/ai?range=${range}${projectId === null ? '' : `&projectId=${projectId}`}`),
  filters: () => request<FilterOptions>('GET', '/filters'),
  status: () => request<{ failedEvents: number }>('GET', '/status'),
  storage: () => request<Storage>('GET', '/storage'),
  projects: () => request<Project[]>('GET', '/projects'),
  createProject: (name: string, platform: Platform) => request<Project>('POST', '/projects', { name, platform }),
  updateProject: ({ id, name, appPackages, storeLogs }: Omit<Project, 'platform' | 'keys'>) =>
    request<Project>('PATCH', `/projects/${id}`, { name, appPackages, storeLogs }),
  deleteProject: (id: number) => request<null>('DELETE', `/projects/${id}`),
  addKey: (projectId: number) => request<Project>('POST', `/projects/${projectId}/keys`),
  setKeyActive: (keyId: number, active: boolean) => request<null>('PATCH', `/keys/${keyId}`, { active }),
}
