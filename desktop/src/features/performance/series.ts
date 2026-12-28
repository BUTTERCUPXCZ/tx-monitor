import { share } from '@/lib/performance'
import type { PerformancePoint } from '@/lib/types'
import type { Series } from './TimeChart'

/* Each kind of number keeps its colour on every page. */
export const TIMES: Series<PerformancePoint>[] = [
  { name: 'Slow', color: 'var(--chart-second)', value: (point) => point.slowMs },
  { name: 'Typical', color: 'var(--chart-main)', value: (point) => point.typicalMs },
]
export const PER_MINUTE: Series<PerformancePoint>[] = [{ name: 'per minute', color: 'var(--chart-main)', value: (point) => point.perMinute }]
export const FAILED: Series<PerformancePoint>[] = [{ name: 'failed', color: 'var(--chart-failed)', value: (point) => share(point.failed, point.count) }]

export const NO_REQUESTS = { isEmpty: (point: PerformancePoint) => point.count === 0, emptyText: 'No requests' }
