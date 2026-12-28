import { useQuery } from '@tanstack/react-query'
import { Folder, Plus } from '@untitledui/icons'
import { useState } from 'react'
import { Choice } from '@/components/app/Choice'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { appKey, type DashboardChoice, ownKey } from '@/lib/dashboard'
import { readyMadeCharts } from '@/lib/metrics'
import { LIVE_CHOICE, type Range } from '@/lib/performance'
import { ChartCard } from './ChartCard'
import { NameDialog } from './NameDialog'
import { OwnDashboard } from './OwnDashboard'

interface Props {
  choice: DashboardChoice
  onChoiceChange: (choice: DashboardChoice) => void
}

export default function DashboardsPage({ choice, onChoiceChange }: Props) {
  const [creating, setCreating] = useState(false)
  const [asTable, setAsTable] = useState(false)
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const dashboards = useQuery({ queryKey: ['dashboards'], queryFn: api.dashboards })
  const error = projects.error ?? dashboards.error
  const retry = () => void Promise.all([projects.refetch(), dashboards.refetch()])

  if (projects.data === undefined || dashboards.data === undefined) {
    return error ? <ErrorNote error={error} onRetry={retry} /> : <Loading>Loading dashboards…</Loading>
  }
  const [firstProject] = projects.data
  if (!firstProject) {
    return (
      <EmptyNote icon={Folder} title="No projects yet" action={<Button onPress={() => navigate({ view: 'projects' })}>Go to projects</Button>}>
        Create a project and connect your app. It then gets its own dashboard.
      </EmptyNote>
    )
  }
  const own = dashboards.data.find((dashboard) => ownKey(dashboard) === choice.selected)
  const app = projects.data.find((project) => appKey(project) === choice.selected) ?? firstProject
  const view = { projects: projects.data, range: choice.range, asTable }
  return (
    <>
      <PageHeader
        title="Dashboards"
        description="Memory, CPU and traffic at a glance. Every app has a dashboard, and you can make your own."
        actions={<Button iconLeading={Plus} onPress={() => setCreating(true)}>New dashboard</Button>}
      />
      {error && <ErrorNote error={error} onRetry={retry} />}
      <div className="flex flex-wrap items-center gap-3">
        <ChoiceSelect
          label="Dashboard"
          className="w-64"
          value={own ? ownKey(own) : appKey(app)}
          choices={[
            ...projects.data.map((project) => ({ value: appKey(project), label: project.name })),
            ...dashboards.data.map((dashboard) => ({ value: ownKey(dashboard), label: `My dashboard: ${dashboard.name}` })),
          ]}
          onChange={(selected) => onChoiceChange({ ...choice, selected })}
        />
        <Choice<Range>
          label="Period"
          value={choice.range}
          choices={{ ...LIVE_CHOICE, HOUR: '1 hour', DAY: '24 hours', WEEK: '7 days', MONTH: '30 days' }}
          onChange={(range) => onChoiceChange({ ...choice, range })}
        />
        <Button color="link-gray" onPress={() => setAsTable(!asTable)}>{asTable ? 'Show as graphs' : 'Show as tables'}</Button>
      </div>
      {choice.range === 'MONTH' && (
        <p className="text-sm text-tertiary">Response time, requests and error rate are kept for 7 days. Memory, CPU and other measurements are kept for 30 days.</p>
      )}
      {own ? (
        <OwnDashboard key={own.id} dashboard={own} {...view} />
      ) : (
        <div className="grid gap-4 grid-cols-[repeat(auto-fill,minmax(min(100%,28rem),1fr))]">
          {readyMadeCharts(app).map((chart) => (
            <ChartCard key={`${app.id} ${chart.type} ${chart.metric}`} chart={chart} project={app} range={choice.range} asTable={asTable} showApp={false} />
          ))}
        </div>
      )}
      {creating && (
        <NameDialog
          onClose={() => setCreating(false)}
          onSaved={(dashboard) => onChoiceChange({ ...choice, selected: ownKey(dashboard) })}
        />
      )}
    </>
  )
}
