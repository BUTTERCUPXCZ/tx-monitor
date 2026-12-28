import { share } from '@/lib/performance'
import type { PerformancePoint } from '@/lib/types'
import type { Series } from './TimeChart'

/* Each kind of number keeps its colour on every page. */
export const TIMES: Series<PerformancePoint>[] = [
  { name: 'Slowest (p99)', color: 'var(--chart-third)', value: (point) => point.slowestMs },
  { name: 'Slow (p95)', color: 'var(--chart-second)', value: (point) => point.slowMs },
  { name: 'Typical (p50)', color: 'var(--chart-main)', value: (point) => point.typicalMs },
]
export const PER_MINUTE: Series<PerformancePoint>[] = [{ name: 'per minute', color: 'var(--chart-main)', value: (point) => point.perMinute }]
export const APDEX: Series<PerformancePoint>[] = [{ name: 'Apdex', color: 'var(--chart-fourth)', value: (point) => point.apdex }]
export const FAILED: Series<PerformancePoint>[] = [{ name: 'failed', color: 'var(--chart-failed)', value: (point) => share(point.failed, point.count) }]

export const NO_REQUESTS = { isEmpty: (point: PerformancePoint) => point.count === 0, emptyText: 'No requests' }
