import { keepPreviousData, useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Card } from '@/components/app/Card'
import { ErrorNote } from '@/components/app/Notice'
import { ChartLegend } from '@/components/application/charts/charts-base'
import { FAILED, NO_REQUESTS, PER_MINUTE, TIMES } from '@/features/performance/series'
import { TimeChart } from '@/features/performance/TimeChart'
import { api } from '@/lib/api'
import { chartWords, metricScale, withoutSingleGaps } from '@/lib/metrics'
import { duration, percent, type Range, rate } from '@/lib/performance'
import { RELOAD_MS } from '@/lib/reload'
import type { Chart, MetricPoint, Project } from '@/lib/types'
import { SeriesTable } from './SeriesTable'

const PERFORMANCE = {
  RESPONSE_TIME: { series: TIMES, shape: 'line', format: duration, atLeast: 10 },
  REQUESTS: { series: PER_MINUTE, shape: 'bar', format: rate, atLeast: 1 },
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

const LIVE = { refetchInterval: RELOAD_MS, placeholderData: keepPreviousData }

function PerformanceCard({ type, ...props }: Props & { type: keyof typeof PERFORMANCE }) {
  const { project, range } = props
  // Page loads are only timed, so a React app fails in the requests it sends.
  const kind = project.platform !== 'REACT' ? 'SERVER' : type === 'ERROR_RATE' ? 'CLIENT' : 'PAGE'
  const query = useQuery({ queryKey: ['performance', project.id, kind, range], queryFn: () => api.performance(project.id, kind, range), ...LIVE })
  const shared = { ...PERFORMANCE[type], ...NO_REQUESTS, points: query.data?.points ?? [], range, stepMs: (query.data?.stepSeconds ?? 0) * 1_000 }
  return (
    <Frame {...props} query={query} isEmpty={query.data?.total.count === 0} legend={type === 'RESPONSE_TIME' && <ChartLegend items={TIMES} />}>
      {props.asTable ? <SeriesTable {...shared} /> : <TimeChart {...shared} label={chartWords(props.chart, project.platform).title} />}
    </Frame>
  )
}

function MetricCard(props: Props) {
  const { project, range } = props
  const name = props.chart.metric ?? ''
  const query = useQuery({ queryKey: ['metrics', project.id, name, range], queryFn: () => api.metric(project.id, name, range), ...LIVE })
  const { convert, format, atLeast } = metricScale(name, query.data?.unit ?? '')
  const counts = query.data?.kind === 'COUNTER'
  const [first, second] = query.data?.points ?? []
  const shared = {
    points: counts ? (query.data?.points ?? []) : withoutSingleGaps(query.data?.points ?? []),
    series: [{ name: counts ? 'per minute' : '', color: 'var(--chart-main)', value: ({ value }: MetricPoint) => (value === null ? null : convert(value)) }],
    isEmpty: ({ value }: MetricPoint) => value === null,
    emptyText: 'Nothing measured',
    range,
    stepMs: first && second ? Date.parse(second.time) - Date.parse(first.time) : 0,
    format,
    atLeast,
  }
  return (
    <Frame {...props} query={query} isEmpty={query.data?.points.every(({ value }) => value === null)}>
      {props.asTable ? <SeriesTable {...shared} /> : <TimeChart {...shared} shape={counts ? 'bar' : 'line'} label={chartWords(props.chart, project.platform).title} />}
    </Frame>
  )
}

interface FrameProps extends Props {
  query: { isPending: boolean; data: unknown; error: Error | null; refetch: () => unknown }
  isEmpty: boolean | undefined
  legend?: ReactNode
  children: ReactNode
}

function Frame({ chart, project, showApp, actions, query, isEmpty, legend, children }: FrameProps) {
  const { title, help } = chartWords(chart, project.platform)
  return (
    <Card
      title={title}
      description={showApp ? project.name : help}
      actions={(legend || actions) && <div className="flex items-center gap-4">{legend}{actions}</div>}
    >
      {query.error && <div className="px-5 pb-3"><ErrorNote error={query.error} onRetry={() => void query.refetch()} /></div>}
      {query.isPending && <Space>Loading…</Space>}
      {isEmpty && <Space>{chart.type === 'METRIC' ? 'The app sent no measurements in this period.' : 'No traffic in this period.'}</Space>}
      {Boolean(query.data) && !isEmpty && children}
    </Card>
  )
}

/** As high as a graph, so cards do not jump when data arrives. */
const Space = ({ children }: { children: ReactNode }) => (
  <p className="flex h-56 items-center justify-center px-5 pb-3 text-center text-sm text-tertiary">{children}</p>
)
