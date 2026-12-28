import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Folder, LineChartUp01 } from '@untitledui/icons'
import type { ReactNode } from 'react'
import { Choice } from '@/components/app/Choice'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import { duration, percent, type PerformanceFilters, type Range, RANGE_WORDS, share } from '@/lib/performance'
import type { Performance, Project, RequestKind } from '@/lib/types'
import { cx } from '@/utils/cx'
import { Graphs } from './Graphs'
import { RELOAD_MS } from '@/lib/reload'
import { RequestList } from './RequestList'
import { SlowestEndpoints } from './SlowestEndpoints'

interface Props {
  filters: PerformanceFilters
  onFiltersChange: (filters: PerformanceFilters) => void
}

export default function PerformancePage({ filters, onFiltersChange }: Props) {
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const project = projects.data?.find(({ id }) => id === filters.projectId) ?? projects.data?.[0]
  const change = (part: Partial<PerformanceFilters>) => onFiltersChange({ ...filters, ...part })

  if (projects.isPending) return <Loading>Loading projects…</Loading>
  if (projects.isError) return <ErrorNote error={projects.error} onRetry={() => void projects.refetch()} />
  if (!project) {
    return (
      <EmptyNote icon={Folder} title="No projects yet" action={<Button onPress={() => navigate({ view: 'projects' })}>Go to projects</Button>}>
        Create a project and connect your app. Its graphs then appear here.
      </EmptyNote>
    )
  }
  const kind = project.platform !== 'REACT' ? 'SERVER' : filters.kind
  return (
    <>
      <PageHeader title="Performance" description="How fast your apps are, how busy they are, and how often they fail" />
      <div className="flex flex-wrap items-center gap-3">
        <ChoiceSelect
          label="App"
          className="w-56"
          value={String(project.id)}
          choices={projects.data.map(({ id, name }) => ({ value: String(id), label: name }))}
          onChange={(id) => change({ projectId: Number(id), endpoint: null })}
        />
        <Choice<Range>
          label="Period"
          value={filters.range}
          choices={{ HOUR: '1 hour', DAY: '24 hours', WEEK: '7 days' }}
          onChange={(range) => change({ range, moment: null })}
        />
        {project.platform === 'REACT' && (
          <Choice<RequestKind>
            label="What to show"
            value={filters.kind}
            choices={{ PAGE: 'Page loads', CLIENT: 'Requests it sends' }}
            onChange={(next) => change({ kind: next, endpoint: null })}
          />
        )}
      </div>
      <Overview project={project} kind={kind} filters={filters} onChange={change} />
    </>
  )
}

interface OverviewProps {
  project: Project
  kind: RequestKind
  filters: PerformanceFilters
  onChange: (change: Partial<PerformanceFilters>) => void
}

function Overview({ project, kind, filters, onChange }: OverviewProps) {
  const { range } = filters
  const things = kind === 'PAGE' ? 'Page loads' : 'Requests'
  const overview = useQuery({
    queryKey: ['performance', project.id, kind, range],
    queryFn: () => api.performance(project.id, kind, range),
    refetchInterval: RELOAD_MS,
    placeholderData: keepPreviousData,
  })
  const problem = overview.isError && <ErrorNote error={overview.error} onRetry={() => void overview.refetch()} />
  if (overview.isPending) return <Loading>Loading the graphs…</Loading>
  if (!overview.data) return problem
  if (overview.data.total.count === 0) {
    return (
      <>
        {problem}
        <EmptyNote icon={LineChartUp01} title={`No ${things.toLowerCase()} in the ${RANGE_WORDS[range]}`}>
          {project.platform === 'REACT'
            ? 'Open or use the app and wait a few seconds. An app that was connected before needs the newest @tx-monitor/react package.'
            : 'Use the app and wait a few seconds. The graphs appear by themselves.'}
        </EmptyNote>
      </>
    )
  }
  return (
    <div className={cx('flex flex-col gap-5', overview.isPlaceholderData && 'opacity-60')}>
      {problem}
      <Totals total={overview.data.total} things={things} canFail={kind !== 'PAGE'} />
      <Graphs data={overview.data} range={range} things={things} canFail={kind !== 'PAGE'} moment={filters.moment} onSelect={(moment) => onChange({ moment })} />
      <div className="grid items-start gap-5 xl:grid-cols-2">
        <SlowestEndpoints
          title={kind === 'PAGE' ? 'Slowest pages' : 'Slowest endpoints'}
          endpoints={overview.data.endpoints}
          selected={filters.endpoint}
          onSelect={(endpoint) => onChange({ endpoint })}
        />
        <RequestList projectId={project.id} kind={kind} things={things} filters={filters} onChange={onChange} />
      </div>
    </div>
  )
}

const Totals = ({ total, things, canFail }: { total: Performance['total']; things: string; canFail: boolean }) => (
  <dl className="grid grid-cols-2 gap-x-6 gap-y-4 rounded-xl bg-primary px-5 py-4 shadow-xs ring-1 ring-secondary lg:grid-cols-4">
    <Total name="Typical time">{duration(total.typicalMs)}</Total>
    <Total name="Slow time">{duration(total.slowMs)}</Total>
    <Total name={things}>{formatCount(total.count)}</Total>
    {canFail && <Total name="Failed">{percent(share(total.failed, total.count))}</Total>}
  </dl>
)

const Total = ({ name, children }: { name: string; children: ReactNode }) => (
  <div>
    <dt className="text-sm text-tertiary">{name}</dt>
    <dd className="mt-1 text-display-xs font-semibold text-primary">{children}</dd>
  </div>
)
