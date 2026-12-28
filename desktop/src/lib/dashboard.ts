import type { Range } from './performance'
import type { Dashboard, Project } from './types'

/** What the dashboards page shows. The open row is "app-3" or "own-5"; null opens the first app. */
export interface DashboardChoice {
  selected: string | null
  range: Range
}

/** The selection after a person closed the open row. */
export const ALL_CLOSED = 'none'

export const DEFAULT_DASHBOARD: DashboardChoice = { selected: null, range: 'HOUR' }

export const appKey = (project: Project) => `app-${project.id}`
export const ownKey = (dashboard: Dashboard) => `own-${dashboard.id}`
