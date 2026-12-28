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
  keys: ProjectKey[]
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
