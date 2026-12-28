import { type Range, rate, share } from '@/lib/performance'
import type { PerformancePoint } from '@/lib/types'
import type { Series } from './TimeChart'

/* Each kind of number keeps its colour on every page. */
export const TIMES: Series<PerformancePoint>[] = [
  { name: 'Slowest (p99)', color: 'var(--chart-third)', value: (point) => point.slowestMs },
  { name: 'Slow (p95)', color: 'var(--chart-second)', value: (point) => point.slowMs },
  { name: 'Typical (p50)', color: 'var(--chart-main)', value: (point) => point.typicalMs },
]
const PER_MINUTE: Series<PerformancePoint>[] = [{ name: 'per minute', color: 'var(--chart-main)', value: (point) => point.perMinute }]
/** Two seconds are too short for a rate: one request would show as 30 per minute. */
const COUNTS: Series<PerformancePoint>[] = [{ name: 'in 2 seconds', color: 'var(--chart-main)', value: (point) => point.count }]
export const trafficOf = (range: Range) => ({ series: range === 'LIVE' ? COUNTS : PER_MINUTE, format: rate, atLeast: 1 })
export const APDEX: Series<PerformancePoint>[] = [{ name: 'Apdex', color: 'var(--chart-fourth)', value: (point) => point.apdex }]
export const FAILED: Series<PerformancePoint>[] = [{ name: 'failed', color: 'var(--chart-failed)', value: (point) => share(point.failed, point.count) }]

export const NO_REQUESTS = { isEmpty: (point: PerformancePoint) => point.count === 0, emptyText: 'No requests' }
