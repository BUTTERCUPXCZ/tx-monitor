import { duration, percent, type Range, rate } from './performance'
import type { Chart, Metric, MetricPoint, Platform, Project } from './types'

const JAVA = { memory: 'jvm.memory.used', cpu: 'jvm.cpu.recent_utilization', threads: 'jvm.thread.count' }
const PYTHON = { memory: 'process.memory.usage', cpu: 'process.cpu.utilization', threads: 'process.thread.count' }

/** Plain words for common metrics. Others keep the name the app gave them. */
const WORDS: Record<string, { title: string; help: string }> = {
  [JAVA.memory]: { title: 'Memory in use', help: 'What the Java app uses now' },
  [JAVA.cpu]: { title: 'CPU', help: 'Share of the whole processor' },
  [JAVA.threads]: { title: 'Threads', help: 'How many tasks can run side by side' },
  [PYTHON.memory]: { title: 'Memory in use', help: 'What the Python app uses now' },
  [PYTHON.cpu]: { title: 'CPU', help: 'Share of the whole processor' },
  [PYTHON.threads]: { title: 'Threads', help: 'How many tasks can run side by side' },
  'jvm.memory.committed': { title: 'Memory reserved', help: 'What Java keeps ready for the app' },
  'jvm.memory.limit': { title: 'Memory limit', help: 'The most that Java may use' },
  'jvm.gc.duration': { title: 'Clean-up pauses', help: 'How long Java stops to free memory' },
}

/** Well-known metrics first, because people look for those most. */
export const knownFirst = (names: string[]) => [...names].sort((a, b) => Number(b in WORDS) - Number(a in WORDS))

const metricCharts = (projectId: number, names: Record<string, string>): Chart[] =>
  Object.values(names).map((metric) => ({ projectId, type: 'METRIC', metric }))

const METRICS: Record<Platform, Record<string, string>> = { REACT: {}, SPRING_BOOT: JAVA, FASTAPI: PYTHON }

/** The dashboard that every app has from the start. */
export const readyMadeCharts = ({ id, platform }: Project): Chart[] => [
  { projectId: id, type: 'RESPONSE_TIME', metric: null },
  { projectId: id, type: 'REQUESTS', metric: null },
  { projectId: id, type: 'ERROR_RATE', metric: null },
  ...metricCharts(id, METRICS[platform]),
]

export function chartWords({ type, metric }: Chart, platform: Platform, range: Range = 'HOUR'): { title: string; help: string } {
  const react = platform === 'REACT'
  switch (type) {
    case 'RESPONSE_TIME':
      return react
        ? { title: 'Load time', help: 'How long pages take to open' }
        : { title: 'Response time', help: 'How long the app takes to answer' }
    case 'REQUESTS':
      if (range === 'LIVE') return { title: react ? 'Page loads' : 'Requests', help: 'In every 2 seconds' }
      return { title: react ? 'Page loads per minute' : 'Requests per minute', help: 'How busy the app is' }
    case 'ERROR_RATE':
      return { title: 'Error rate', help: react ? 'How many of 100 requests it sent failed' : 'How many of 100 requests failed' }
    case 'METRIC':
      return WORDS[metric ?? ''] ?? { title: metric ?? '', help: 'Measured by the app' }
  }
}

export interface MetricScale {
  /** Converts a value to the unit that is shown. */
  convert: (value: number) => number
  format: (value: number) => string
  atLeast: number
}

/** Units follow OpenTelemetry: "By" is bytes and "s" is seconds. */
export function metricScale(name: string, unit: string): MetricScale {
  const same = (value: number) => value
  if (unit === 'By') return { convert: (bytes) => bytes / 1e6, format: megabytes, atLeast: 10 }
  if (unit === 's') return { convert: (seconds) => seconds * 1_000, format: duration, atLeast: 10 }
  if (unit === 'ms') return { convert: same, format: duration, atLeast: 10 }
  if (/(utilization|ratio)$/.test(name)) return { convert: (part) => part * 100, format: percent, atLeast: 10 }
  return { convert: same, format: rate, atLeast: 1 }
}

const megabytes = (value: number) => (value >= 1_000 ? `${rate(value / 1_000)} GB` : `${rate(value)} MB`)

/** Apps measure about once a minute, so one empty minute between two values is not a real gap. */
export const withoutSingleGaps = (points: Metric['points']): MetricPoint[] =>
  points.filter(({ value }, index) => value !== null || (points[index - 1]?.value ?? null) === null || (points[index + 1]?.value ?? null) === null)

/** Apps may measure every 10 seconds, which leaves a few empty steps of 2 seconds in between. */
const LONGEST_WAIT = 7

/** Keeps the last level until the next measurement. A longer silence stays a gap. */
export function holdLevel(points: MetricPoint[]): MetricPoint[] {
  let last = -1
  return points.map((point, index) => {
    if (point.value !== null) {
      last = index
      return point
    }
    const next = points.findIndex(({ value }, other) => other > index && value !== null)
    return last >= 0 && next >= 0 && next - last <= LONGEST_WAIT ? { ...point, value: points[last]?.value ?? null } : point
  })
}

/** What an app measured in the last 20 seconds. A stopped app has no value for now. */
export const measuredNow = (points: MetricPoint[]): number | null => points.slice(-10).findLast(({ value }) => value !== null)?.value ?? null
