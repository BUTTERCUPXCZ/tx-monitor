import { useQuery } from '@tanstack/react-query'
import { Folder, Plus } from '@untitledui/icons'
import { useState } from 'react'
import { Choice } from '@/components/app/Choice'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { useAttention } from '@/hooks/use-attention'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { ALL_CLOSED, appKey, type DashboardChoice, ownKey } from '@/lib/dashboard'
import { LIVE_CHOICE, type Range } from '@/lib/performance'
import { AppRow, DashboardRow } from './AppRow'
import { NameDialog } from './NameDialog'
import { OwnDashboard } from './OwnDashboard'

interface Props {
  choice: DashboardChoice
  onChoiceChange: (choice: DashboardChoice) => void
}

/** How every app is doing. The graphs of each app and your own dashboards open below it. */
export default function DashboardsPage({ choice, onChoiceChange }: Props) {
  const [creating, setCreating] = useState(false)
  const [asTable, setAsTable] = useState(false)
  const { apps, checking, ...attention } = useAttention()
  const dashboards = useQuery({ queryKey: ['dashboards'], queryFn: api.dashboards })
  const error = attention.error ?? dashboards.error
  const retry = () => {
    attention.retry()
    if (dashboards.error) void dashboards.refetch()
  }

  if (apps === undefined) {
    return error ? <ErrorNote error={error} onRetry={retry} /> : <Loading>Checking your apps…</Loading>
  }
  const [first] = apps
  if (!first) {
    return (
      <EmptyNote icon={Folder} title="No projects yet" action={<Button onPress={() => navigate({ view: 'projects' })}>Go to projects</Button>}>
        Create a project and connect your app. It then gets its own dashboard.
      </EmptyNote>
    )
  }
  const well = apps.filter(({ health }) => health === 'ok').length
  const summary = `${well} of ${apps.length} ${apps.length === 1 ? 'app is' : 'apps are'} running well.`

  const opened = choice.selected ?? appKey(first.project)
  const toggle = (key: string) => () => onChoiceChange({ ...choice, selected: opened === key ? ALL_CLOSED : key })
  const view = { range: choice.range, asTable }
  return (
    <>
      <PageHeader title="Dashboards" description={attention.error ? 'Could not check everything.' : checking ? 'Checking your apps…' : summary} />
      {error && <ErrorNote error={error} onRetry={retry} />}

      <section aria-labelledby="your-apps" className="mt-2">
        <div className="flex flex-wrap items-center gap-x-4 gap-y-3">
          <h2 id="your-apps" className="flex-1 text-xl font-medium whitespace-nowrap text-primary">Your apps</h2>
          <Button color="link-gray" onPress={() => setAsTable(!asTable)}>{asTable ? 'Show as graphs' : 'Show as tables'}</Button>
          <Choice<Range>
            label="Period"
            value={choice.range}
            choices={{ ...LIVE_CHOICE, HOUR: '1 hour', DAY: '24 hours', WEEK: '7 days', MONTH: '30 days' }}
            onChange={(range) => onChoiceChange({ ...choice, range })}
          />
        </div>
        {choice.range === 'MONTH' && (
          <p className="mt-2 text-sm text-tertiary">Response time, requests and error rate are kept for 7 days. Memory, CPU and other measurements are kept for 30 days.</p>
        )}
        <ul className="mt-2">
          {apps.map((app) => <AppRow key={app.project.id} {...app} {...view} open={opened === appKey(app.project)} onToggle={toggle(appKey(app.project))} />)}
        </ul>
      </section>

      <section aria-labelledby="own-dashboards" className="mt-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 id="own-dashboards" className="text-xl font-medium text-primary">My dashboards</h2>
          <Button color="secondary" iconLeading={Plus} onPress={() => setCreating(true)}>New dashboard</Button>
        </div>
        {dashboards.data?.length === 0 && <p className="mt-2 text-sm text-tertiary">Put the graphs you look at most together, from any of your apps.</p>}
        <ul className="mt-2">
          {dashboards.data?.map((dashboard) => (
            <DashboardRow
              key={dashboard.id}
              title={dashboard.name}
              detail={dashboard.charts.length === 1 ? '1 graph' : `${dashboard.charts.length} graphs`}
              open={opened === ownKey(dashboard)}
              onToggle={toggle(ownKey(dashboard))}
            >
              <OwnDashboard dashboard={dashboard} projects={apps.map(({ project }) => project)} {...view} />
            </DashboardRow>
          ))}
        </ul>
      </section>
      {creating && <NameDialog onClose={() => setCreating(false)} onSaved={(dashboard) => onChoiceChange({ ...choice, selected: ownKey(dashboard) })} />}
    </>
  )
}
