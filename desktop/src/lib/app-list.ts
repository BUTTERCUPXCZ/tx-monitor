import { share } from './performance'
import type { Platform, TrafficKind } from './types'

/** One app in the list. Page loads have no failures; without requests there is no time and score. */
export interface AppPerformance {
  projectId: number
  name: string
  platform: Platform
  kind: TrafficKind
  count: number
  failed: number
  perSecond: number
  slowestMs: number | null
  apdex: number | null
}

export type AppColumn = 'slowest' | 'failed' | 'perSecond' | 'apdex'

/** Null when there is nothing to show. Page loads are only timed, so they never fail. */
export function appValue(app: AppPerformance, column: AppColumn): number | null {
  if (app.count === 0) return null
  if (column === 'failed') return app.kind === 'PAGE' ? null : share(app.failed, app.count)
  if (column === 'perSecond') return app.perSecond
  return column === 'slowest' ? app.slowestMs : app.apdex
}

/** Apps without a value stay at the end in both directions. */
export function sortApps(apps: AppPerformance[], column: AppColumn | 'name', descending: boolean): AppPerformance[] {
  const sign = descending ? -1 : 1
  return [...apps].sort((a, b) => {
    const byName = a.name.localeCompare(b.name)
    if (column === 'name') return sign * byName
    const [first, second] = [appValue(a, column), appValue(b, column)]
    if (first === null || second === null) return Number(first === null) - Number(second === null) || byName
    return sign * (first - second) || byName
  })
}
