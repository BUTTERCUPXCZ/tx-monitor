import type { Arrival } from './arrival'

export type Level = 'INFO' | 'WARNING' | 'ERROR' | 'FATAL'
export type IssueStatus = 'OPEN' | 'RESOLVED' | 'IGNORED'
export type Platform = 'REACT' | 'SPRING_BOOT' | 'FASTAPI'

export interface Issue {
  id: number
  projectId: number
  projectName: string
  platform: Platform
  exceptionType: string | null
  title: string
  location: string | null
  level: Level
  status: IssueStatus
  eventCount: number
  firstSeen: string
  lastSeen: string
}

export interface Page<T> {
  items: T[]
  total: number
}

export interface EventSummary {
  id: number
  issueId: number | null
  projectName: string
  exceptionType: string | null
  message: string | null
  environment: string | null
  release: string | null
  traceId: string | null
  occurredAt: string
}

export interface StackFrame {
  function: string
  file: string
  line: number | null
  column: number | null
  inApp: boolean
}

export interface EventDetail {
  id: number
  issueId: number | null
  frames: StackFrame[]
  error: {
    exceptionType: string | null
    message: string | null
    stacktrace: string | null
    traceId: string | null
    serviceName: string | null
    environment: string | null
    release: string | null
    source: 'LOG' | 'SPAN'
    attributes: Record<string, string>
    occurredAt: string
  }
}

export interface ProjectKey {
  id: number
  publicKey: string
  active: boolean
}

export interface Project {
  id: number
  name: string
  platform: Platform
  appPackages: string[]
  storeLogs: boolean
  keys: ProjectKey[]
  /** Kinds that never arrived are left out. */
  arrivals: Arrival[]
}

export interface FilterOptions {
  environments: string[]
  releases: string[]
}

export interface Settings {
  server: string
  notifications: boolean
  closeToTray: boolean
}

export interface Connection {
  hasToken: boolean
  live: boolean
}

/** What the graphs can show: page loads, requests an app answers, or requests it sends. */
export type RequestKind = 'PAGE' | 'SERVER' | 'CLIENT'

/** What the performance page measures: also the queries and requests that an app sends. */
export type TrafficKind = RequestKind | 'DATABASE' | 'EXTERNAL'

export interface PerformancePoint {
  time: string
  count: number
  failed: number
  perMinute: number
  typicalMs: number | null
  slowMs: number | null
  slowestMs: number | null
  /** From 0 to 1: how many answers came in good time. */
  apdex: number | null
}

export interface EndpointNumbers {
  endpoint: string
  count: number
  failed: number
  typicalMs: number
  slowMs: number
  slowestMs: number
}

export interface Performance {
  total: Omit<EndpointNumbers, 'endpoint'> & { apdex: number }
  stepSeconds: number
  goalMs: number
  points: PerformancePoint[]
  endpoints: EndpointNumbers[]
}

export interface RequestSummary {
  traceId: string
  endpoint: string
  startedAt: string
  durationMs: number
  failed: boolean
  status: number
  environment: string
}

export interface TraceStep {
  spanId: string
  parentId: string
  projectId: number
  projectName: string
  kind: RequestKind | 'AI' | 'CONSUMER' | 'PRODUCER' | 'INTERNAL'
  name: string
  endpoint: string
  startedAt: string
  durationMs: number
  failed: boolean
  status: number
  attributes: Record<string, string>
}

export interface Trace {
  steps: TraceStep[]
  errors: EventSummary[]
}

export type LogLevel = 'DEBUG' | Level

export interface Log {
  id: string
  projectName: string
  loggedAt: string
  level: LogLevel
  message: string
  logger: string
  traceId: string
  environment: string
  release: string
  attributes: Record<string, string>
}

export type MetricKind = 'LEVEL' | 'COUNTER' | 'AVERAGE'

export interface MetricInfo {
  name: string
  kind: MetricKind
  unit: string
}

export interface MetricPoint {
  time: string
  value: number | null
}

export interface Metric {
  kind: MetricKind
  unit: string
  points: MetricPoint[]
}

export interface Chart {
  projectId: number
  type: 'RESPONSE_TIME' | 'REQUESTS' | 'ERROR_RATE' | 'METRIC'
  /** Only for METRIC. */
  metric: string | null
}

export interface Dashboard {
  id: number
  name: string
  charts: Chart[]
}

export type AlertKind = 'SLOW' | 'FAILING' | 'DOWN'

/** The limit is in milliseconds for SLOW, in percent for FAILING, and in failed checks for DOWN. */
export interface AlertRule {
  id: number
  projectId: number
  projectName: string
  platform: Platform
  /** The uptime check of a DOWN alert. */
  checkName: string | null
  kind: AlertKind
  threshold: number
  active: boolean
  firingSince: string | null
}

export interface Alert {
  id: number
  projectId: number
  projectName: string
  checkName: string | null
  kind: AlertKind
  threshold: number
  worst: number
  startedAt: string
  endedAt: string | null
}

export interface UptimeCheck {
  id: number
  projectId: number
  projectName: string
  name: string
  url: string
  active: boolean
  /** Null before the first check. */
  up: boolean | null
  checkedAt: string | null
  durationMs: number | null
  problem: string | null
}

export interface UptimePoint {
  time: string
  count: number
  failed: number
  typicalMs: number | null
}

export interface Uptime {
  check: UptimeCheck
  points: UptimePoint[]
}

export interface AiNumbers {
  count: number
  failed: number
  inputTokens: number
  outputTokens: number
  typicalMs: number | null
  slowMs: number | null
}

export interface AiModel {
  model: string
  provider: string
  numbers: AiNumbers
}

export interface AiOverview {
  total: AiNumbers
  stepSeconds: number
  points: { time: string; numbers: AiNumbers }[]
  models: AiModel[]
}

/** One request in the search, described by its first step. */
export interface TraceSummary {
  traceId: string
  endpoint: string
  kind: TraceStep['kind']
  startedAt: string
  durationMs: number
  failed: boolean
  status: number
  apps: string[]
  steps: number
  failedSteps: number
}
