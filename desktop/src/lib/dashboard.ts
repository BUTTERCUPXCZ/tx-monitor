import type { Range } from './performance'
import type { Dashboard, Project } from './types'

/** What the dashboards page shows. The selection is "app-3" or "own-5". */
export interface DashboardChoice {
  selected: string | null
  range: Range
}

export const DEFAULT_DASHBOARD: DashboardChoice = { selected: null, range: 'HOUR' }

export const appKey = (project: Project) => `app-${project.id}`
export const ownKey = (dashboard: Dashboard) => `own-${dashboard.id}`
