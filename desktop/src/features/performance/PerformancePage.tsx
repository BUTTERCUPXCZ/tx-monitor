import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { ArrowLeft, Folder, LineChartUp01 } from '@untitledui/icons'
import { Choice } from '@/components/app/Choice'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageTabs } from '@/components/app/PageTabs'
import { PageHeader } from '@/components/app/PageHeader'
import { Total, Totals } from '@/components/app/Totals'
import { Button } from '@/components/base/buttons/button'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import { duration, kindFor, LIVE_CHOICE, percent, PERFORMANCE_RANGES, type PerformanceFilters, type Range, RANGE_WORDS, score, share, tabsOf } from '@/lib/performance'
import type { Performance, Project, TrafficKind } from '@/lib/types'
import { cx } from '@/utils/cx'
import { Graphs } from './Graphs'
import { KeyOperations } from './KeyOperations'
import { reloadMs } from '@/lib/reload'
import { RequestList } from './RequestList'

interface Props {
  projectId: number
  filters: PerformanceFilters
  onFiltersChange: (filters: PerformanceFilters) => void
}

/** The graphs of one app. */
export default function PerformancePage({ projectId, filters, onFiltersChange }: Props) {
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const project = projects.data?.find(({ id }) => id === projectId)
  const change = (part: Partial<PerformanceFilters>) => onFiltersChange({ ...filters, ...part })

  if (projects.isPending) return <Loading>Loading projects…</Loading>
  if (projects.isError) return <ErrorNote error={projects.error} onRetry={() => void projects.refetch()} />
  if (!project) {
    return (
      <EmptyNote icon={Folder} title="This app no longer exists" action={<Button onPress={() => navigate({ view: 'performance' })}>Show all apps</Button>}>
        Its project was deleted.
      </EmptyNote>
    )
  }
  const kind = kindFor(project.platform, filters.kind)
  return (
    <>
      <PageHeader before={<BackLink />} title={project.name} description="How fast this app is, how busy it is, and how often it fails" />
      <div className="flex flex-wrap items-center gap-3">
        <ChoiceSelect
          label="App"
          className="w-56"
          value={String(project.id)}
          choices={projects.data.map(({ id, name }) => ({ value: String(id), label: name }))}
          onChange={(id) => navigate({ view: 'performance', id: Number(id) })}
        />
        <Choice<Range>
          label="Period"
          value={filters.range}
          choices={{ ...LIVE_CHOICE, ...PERFORMANCE_RANGES }}
          onChange={(range) => change({ range, moment: null })}
        />
      </div>
      <PageTabs label="What to show" value={kind} choices={tabsOf(project.platform)} onChange={(next) => change({ kind: next, endpoint: null })} />
      <Overview project={project} kind={kind} filters={filters} onChange={change} />
    </>
  )
}

const BackLink = () => (
  <Button color="link-gray" iconLeading={ArrowLeft} onPress={() => navigate({ view: 'performance' })} className="self-start">All apps</Button>
)

const WAIT = 'Use the app and wait a few seconds. The graphs appear by themselves.'
const OLD_REACT = 'Open or use the app and wait a few seconds. An app that was connected before needs the newest @tx-monitor/react package.'

const WORDS: Record<TrafficKind, { things: string; table: string; empty: string }> = {
  PAGE: { things: 'Page loads', table: 'Pages', empty: OLD_REACT },
  CLIENT: { things: 'Requests', table: 'Key operations', empty: OLD_REACT },
  SERVER: { things: 'Requests', table: 'Key operations', empty: WAIT },
  DATABASE: { things: 'Database calls', table: 'Queries', empty: 'The app sent no queries, or its database library is not measured by OpenTelemetry.' },
  EXTERNAL: { things: 'Calls', table: 'Services it calls', empty: 'The app called no other service, or its HTTP library is not measured by OpenTelemetry.' },
}

interface OverviewProps {
  project: Project
  kind: TrafficKind
  filters: PerformanceFilters
  onChange: (change: Partial<PerformanceFilters>) => void
}

function Overview({ project, kind, filters, onChange }: OverviewProps) {
  const { range } = filters
  const { things, table, empty } = WORDS[kind]
  const overview = useQuery({
    queryKey: ['performance', project.id, kind, range],
    queryFn: () => api.performance(project.id, kind, range),
    refetchInterval: reloadMs(range),
    placeholderData: keepPreviousData,
  })
  const problem = overview.isError && <ErrorNote error={overview.error} onRetry={() => void overview.refetch()} />
  if (overview.isPending) return <Loading>Loading the graphs…</Loading>
  if (!overview.data) return problem
  // Live graphs stay open while they wait for the next request.
  if (overview.data.total.count === 0 && range !== 'LIVE') {
    return (
      <>
        {problem}
        <EmptyNote icon={LineChartUp01} title={`No ${things.toLowerCase()} in the ${RANGE_WORDS[range]}`}>
          {empty}
        </EmptyNote>
      </>
    )
  }
  return (
    <div className={cx('flex flex-col gap-4', overview.isPlaceholderData && 'opacity-60')}>
      {problem}
      <Overall total={overview.data.total} things={things} canFail={kind !== 'PAGE'} />
      <Graphs data={overview.data} range={range} things={things} canFail={kind !== 'PAGE'} moment={filters.moment} onSelect={(moment) => onChange({ moment })} />
      <div className="grid items-start gap-4 @min-[90rem]:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
        <KeyOperations title={table} canFail={kind !== 'PAGE'} endpoints={overview.data.endpoints} selected={filters.endpoint} onSelect={(endpoint) => onChange({ endpoint })} />
        <RequestList projectId={project.id} kind={kind} things={things} filters={filters} onChange={onChange} />
      </div>
    </div>
  )
}

const Overall = ({ total, things, canFail }: { total: Performance['total']; things: string; canFail: boolean }) => (
  <Totals>
    <Total name="Typical time">{total.count ? duration(total.typicalMs) : '–'}</Total>
    <Total name="Slow time">{total.count ? duration(total.slowMs) : '–'}</Total>
    <Total name="Slowest time">{total.count ? duration(total.slowestMs) : '–'}</Total>
    <Total name="Apdex">{total.count ? score(total.apdex) : '–'}</Total>
    <Total name={things}>{formatCount(total.count)}</Total>
    {canFail && <Total name="Failed">{total.count ? percent(share(total.failed, total.count)) : '–'}</Total>}
  </Totals>
)
