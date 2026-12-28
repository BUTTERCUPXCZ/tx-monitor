import type { Platform, TrafficKind } from './types'

export type Range = 'LIVE' | 'HOUR' | 'DAY' | 'WEEK' | 'MONTH'

/** A period of the graphs that was selected, as Unix milliseconds. */
export interface Moment {
  from: number
  to: number
}

/** What the graphs of an app show. Kept while a request is open. */
export interface PerformanceFilters {
  /** The app that the endpoint and moment belong to. */
  projectId: number | null
  /** Which tab is open. An app that does not have it shows its first one. */
  kind: TrafficKind
  range: Range
  endpoint: string | null
  moment: Moment | null
  failedOnly: boolean
}

export const DEFAULT_PERFORMANCE: PerformanceFilters = {
  projectId: null,
  kind: 'PAGE',
  range: 'HOUR',
  endpoint: null,
  moment: null,
  failedOnly: false,
}

/** The filters for one app. What was selected in another app does not exist here. */
export const filtersFor = (filters: PerformanceFilters, projectId: number): PerformanceFilters =>
  filters.projectId === projectId ? filters : { ...filters, projectId, endpoint: null, moment: null }

export const PERFORMANCE_RANGES: Partial<Record<Range, string>> = { HOUR: '1 hour', DAY: '24 hours', WEEK: '7 days' }

/** Live is for one app or dashboard, because its graphs reload every two seconds. */
export const LIVE_CHOICE = { LIVE: 'Live' } as const

const TABS: Record<'browser' | 'server', Partial<Record<TrafficKind, string>>> = {
  browser: { PAGE: 'Page loads', CLIENT: 'Requests it sends' },
  server: { SERVER: 'Overview', DATABASE: 'Database calls', EXTERNAL: 'Other services' },
}

export const tabsOf = (platform: Platform) => TABS[platform === 'REACT' ? 'browser' : 'server']

export function kindFor(platform: Platform, wanted: TrafficKind): TrafficKind {
  if (wanted in tabsOf(platform)) return wanted
  return platform === 'REACT' ? 'PAGE' : 'SERVER'
}

const RANGE_MS: Record<Range, number> = { LIVE: 120_000, HOUR: 3_600_000, DAY: 86_400_000, WEEK: 604_800_000, MONTH: 2_592_000_000 }

export const RANGE_WORDS: Record<Range, string> = { LIVE: 'last 2 minutes', HOUR: 'last hour', DAY: 'last 24 hours', WEEK: 'last 7 days', MONTH: 'last 30 days' }

/** The period of the request list: the selected moment, or everything the graphs show. */
export function requestQuery(filters: PerformanceFilters, projectId: number, kind: TrafficKind, now = Date.now()): string {
  const { from, to } = filters.moment ?? { from: now - RANGE_MS[filters.range], to: now + 60_000 }
  const query = new URLSearchParams({
    projectId: String(projectId),
    kind,
    from: new Date(from).toISOString(),
    to: new Date(to).toISOString(),
    failedOnly: String(filters.failedOnly),
  })
  if (filters.endpoint !== null) query.set('endpoint', filters.endpoint)
  return query.toString()
}

/** Short texts for times, such as "85 ms" and "1.25 s". */
export function duration(ms: number): string {
  if (ms >= 60_000) return `${trim(ms / 60_000, 1)} min`
  if (ms >= 1_000) return `${trim(ms / 1_000, 2)} s`
  if (ms > 0 && ms < 0.1) return '<0.1 ms'
  return `${trim(ms, ms < 10 ? 1 : 0)} ms`
}

/** Scale values from 0 to at least the given value, in steps that are easy to read. */
export function evenTicks(most: number): number[] {
  const size = 10 ** Math.floor(Math.log10(most / 4))
  const step = ([1, 2, 5, 10].find((factor) => factor * size * 4 >= most) ?? 10) * size
  return Array.from({ length: Math.ceil(most / step) + 1 }, (_, index) => index * step)
}

export const share = (part: number, whole: number) => (whole === 0 ? 0 : (part / whole) * 100)

export const percent = (value: number) => `${trim(value, value < 10 ? 1 : 0)}%`

/** The Apdex score, such as "0.95". */
export const score = (value: number) => value.toLocaleString('en', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

export const rate = (value: number) => trim(value, value < 10 ? 1 : 0)

/** Requests per second, which are often far below one. */
export const perSecond = (value: number) => (value > 0 && value < 0.01 ? '<0.01' : trim(value, value < 100 ? 2 : 0))

function trim(value: number, digits: number): string {
  return value.toLocaleString('en', { maximumFractionDigits: digits })
}

const hour = new Intl.DateTimeFormat('en', { hour: 'numeric', minute: '2-digit' })
const second = new Intl.DateTimeFormat('en', { hour: 'numeric', minute: '2-digit', second: '2-digit' })
const day = new Intl.DateTimeFormat('en', { month: 'short', day: 'numeric' })
const dayAndHour = new Intl.DateTimeFormat('en', { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' })

export const axisTime = (time: number, range: Range) => (range === 'WEEK' || range === 'MONTH' ? day : hour).format(time)

/** Live graphs keep three fixed times and move behind them, so that nothing flickers. */
export function liveTicks(times: number[]): { time: number; text: string }[] {
  const texts = ['2 min ago', '1 min ago', 'Now']
  return texts.flatMap((text, index) => {
    const time = times[Math.round(((times.length - 1) * index) / 2)]
    return time === undefined ? [] : [{ time, text }]
  })
}

export function momentText({ from, to }: Moment, range: Range): string {
  if (range === 'LIVE') return second.format(from)
  return `${(range === 'HOUR' ? hour : dayAndHour).format(from)} – ${hour.format(to)}`
}
