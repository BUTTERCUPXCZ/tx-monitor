import { keepPreviousData, useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Card } from '@/components/app/Card'
import { ErrorNote } from '@/components/app/Notice'
import { ChartLegend } from '@/components/application/charts/charts-base'
import { FAILED, NO_REQUESTS, TIMES, trafficOf } from '@/features/performance/series'
import { TimeChart } from '@/features/performance/TimeChart'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import { chartWords, holdLevel, measuredNow, metricScale, withoutSingleGaps } from '@/lib/metrics'
import { duration, percent, type Range, RANGE_WORDS, share } from '@/lib/performance'
import { reloadMs } from '@/lib/reload'
import type { Chart, MetricPoint, Performance, Project } from '@/lib/types'
import { SeriesTable } from './SeriesTable'

const PERFORMANCE = {
  RESPONSE_TIME: { series: TIMES, shape: 'line', format: duration, atLeast: 10 },
  REQUESTS: { ...trafficOf('HOUR'), shape: 'bar' },
  ERROR_RATE: { series: FAILED, shape: 'bar', format: percent, atLeast: 10 },
} as const

interface Props {
  chart: Chart
  project: Project
  range: Range
  asTable: boolean
  /** Own dashboards mix apps, so each graph says whose numbers it shows. */
  showApp: boolean
  actions?: ReactNode
}

export function ChartCard(props: Props) {
  return props.chart.type === 'METRIC' ? <MetricCard {...props} /> : <PerformanceCard {...props} type={props.chart.type} />
}

const reloading = (range: Range) => ({ refetchInterval: reloadMs(range), placeholderData: keepPreviousData })

/** The number above a live graph of requests, for the whole two minutes. */
function liveNumber(type: keyof typeof PERFORMANCE, total?: Performance['total']): string | null {
  if (type === 'REQUESTS') return formatCount(total?.count ?? 0)
  if (!total?.count) return null
  return type === 'RESPONSE_TIME' ? duration(total.typicalMs) : percent(share(total.failed, total.count))
}

function PerformanceCard({ type, ...props }: Props & { type: keyof typeof PERFORMANCE }) {
  const { project, range } = props
  // Page loads are only timed, so a React app fails in the requests it sends.
  const kind = project.platform !== 'REACT' ? 'SERVER' : type === 'ERROR_RATE' ? 'CLIENT' : 'PAGE'
  const query = useQuery({ queryKey: ['performance', project.id, kind, range], queryFn: () => api.performance(project.id, kind, range), ...reloading(range) })
  const live = range === 'LIVE'
  const shared = { ...PERFORMANCE[type], ...(type === 'REQUESTS' && trafficOf(range)), ...NO_REQUESTS, points: query.data?.points ?? [], range, stepMs: (query.data?.stepSeconds ?? 0) * 1_000 }
  return (
    <Frame
      {...props}
      query={query}
      isEmpty={!live && query.data?.total.count === 0}
      now={live && <Now value={liveNumber(type, query.data?.total)} when={`${type === 'RESPONSE_TIME' ? 'typical, ' : ''}${RANGE_WORDS.LIVE}`} none="No requests" />}
      legend={type === 'RESPONSE_TIME' && <ChartLegend items={TIMES} />}
    >
      {props.asTable ? <SeriesTable {...shared} /> : <TimeChart {...shared} label={chartWords(props.chart, project.platform).title} />}
    </Frame>
  )
}

function MetricCard(props: Props) {
  const { project, range } = props
  const name = props.chart.metric ?? ''
  const query = useQuery({ queryKey: ['metrics', project.id, name, range], queryFn: () => api.metric(project.id, name, range), ...reloading(range) })
  const { convert, format, atLeast } = metricScale(name, query.data?.unit ?? '')
  const counts = query.data?.kind === 'COUNTER'
  const live = range === 'LIVE'
  const all = query.data?.points ?? []
  const [first, second] = all
  const stepMs = first && second ? Date.parse(second.time) - Date.parse(first.time) : 0
  // The server answers per minute. A live graph shows what was added in each step.
  const part = counts && live ? stepMs / 60_000 : 1
  const latest = measuredNow(all)
  const shared = {
    points: counts ? all : live ? (query.data?.kind === 'LEVEL' ? holdLevel(all) : all) : withoutSingleGaps(all),
    series: [{ name: counts ? (live ? 'in 2 seconds' : 'per minute') : '', color: 'var(--chart-main)', value: ({ value }: MetricPoint) => (value === null ? null : convert(value * part)) }],
    isEmpty: ({ value }: MetricPoint) => value === null,
    emptyText: 'Nothing measured',
    range,
    stepMs,
    format,
    atLeast,
  }
  return (
    <Frame {...props} query={query} isEmpty={query.data && all.every(({ value }) => value === null)} now={live && <Now value={latest === null ? null : format(convert(latest * part))} when="now" none="No new measurements" />}>
      {props.asTable ? <SeriesTable {...shared} /> : <TimeChart {...shared} shape={counts ? 'bar' : 'line'} label={chartWords(props.chart, project.platform).title} />}
    </Frame>
  )
}

interface FrameProps extends Props {
  query: { isPending: boolean; data: unknown; error: Error | null; refetch: () => unknown }
  isEmpty: boolean | undefined
  legend?: ReactNode
  /** The large number above a live graph. */
  now?: ReactNode
  children: ReactNode
}

function Frame({ chart, project, range, showApp, actions, query, isEmpty, legend, now, children }: FrameProps) {
  const { title, help } = chartWords(chart, project.platform, range)
  return (
    <Card
      title={title}
      description={showApp ? project.name : help}
      actions={(legend || actions) && <div className="flex items-center gap-4">{legend}{actions}</div>}
    >
      {query.error && <div className="px-5 pb-3"><ErrorNote error={query.error} onRetry={() => void query.refetch()} /></div>}
      {query.isPending && <Space>Loading…</Space>}
      {isEmpty && <Space>{chart.type === 'METRIC' ? 'The app sent no measurements in this period.' : 'No traffic in this period.'}</Space>}
      {Boolean(query.data) && !isEmpty && <>{now}{children}</>}
    </Card>
  )
}

const Now = ({ value, when, none }: { value: string | null; when: string; none: string }) => (
  <p className="mb-2 flex h-8 items-baseline gap-2 px-5 tabular-nums">
    {value !== null && <span className="text-display-xs text-primary">{value}</span>}
    <span className="text-sm leading-8 text-tertiary">{value === null ? none : when}</span>
  </p>
)

/** As high as a graph, so cards do not jump when data arrives. */
const Space = ({ children }: { children: ReactNode }) => (
  <p className="flex h-56 items-center justify-center px-5 pb-3 text-center text-sm text-tertiary">{children}</p>
)
