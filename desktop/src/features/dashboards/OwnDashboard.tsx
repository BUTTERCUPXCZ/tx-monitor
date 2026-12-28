import { useMutation, useQueryClient } from '@tanstack/react-query'
import { BarChart01, Plus, XClose } from '@untitledui/icons'
import { useState } from 'react'
import { FormDialog } from '@/components/app/FormDialog'
import { EmptyNote, ErrorNote } from '@/components/app/Notice'
import { Button } from '@/components/base/buttons/button'
import { IconButton } from '@/components/base/buttons/icon-button'
import { api } from '@/lib/api'
import type { Range } from '@/lib/performance'
import type { Dashboard, Project } from '@/lib/types'
import { AddChartDialog } from './AddChartDialog'
import { ChartCard } from './ChartCard'
import { NameDialog } from './NameDialog'

const MOST_CHARTS = 20

interface Props {
  dashboard: Dashboard
  projects: Project[]
  range: Range
  asTable: boolean
}

export function OwnDashboard({ dashboard, projects, range, asTable }: Props) {
  const [dialog, setDialog] = useState<'add' | 'rename' | 'delete' | null>(null)
  const client = useQueryClient()
  const refresh = () => client.invalidateQueries({ queryKey: ['dashboards'] })
  const update = useMutation({ mutationFn: api.updateDashboard, onSuccess: refresh })
  const remove = useMutation({ mutationFn: () => api.deleteDashboard(dashboard.id), onSuccess: refresh })
  const close = () => setDialog(null)
  // The graphs of a deleted app are left out, and disappear for good with the next change.
  const charts = dashboard.charts.flatMap((chart) => {
    const project = projects.find(({ id }) => id === chart.projectId)
    return project ? [{ chart, project }] : []
  })
  const kept = charts.map(({ chart }) => chart)
  const addButton = <Button color="secondary" iconLeading={Plus} isDisabled={kept.length >= MOST_CHARTS} onPress={() => setDialog('add')}>Add graph</Button>
  return (
    <>
      <div className="flex flex-wrap items-center gap-3">
        {kept.length > 0 && addButton}
        <Button color="tertiary" onPress={() => setDialog('rename')}>Rename</Button>
        <Button color="tertiary" onPress={() => setDialog('delete')}>Delete dashboard</Button>
      </div>
      {update.error && <ErrorNote error={update.error} />}
      {charts.length === 0 && (
        <EmptyNote icon={BarChart01} title="This dashboard is empty" action={addButton}>
          Add the graphs you look at most, from any of your apps.
        </EmptyNote>
      )}
      <div className="grid gap-4 grid-cols-[repeat(auto-fill,minmax(min(100%,28rem),1fr))]">
        {charts.map(({ chart, project }, index) => (
          <ChartCard
            key={`${project.id} ${chart.type} ${chart.metric}`}
            {...{ chart, project, range, asTable }}
            showApp
            actions={
              <IconButton
                icon={XClose}
                label="Remove graph"
                isDisabled={update.isPending}
                onPress={() => update.mutate({ ...dashboard, charts: kept.filter((_, other) => other !== index) })}
              />
            }
          />
        ))}
      </div>
      {dialog === 'add' && <AddChartDialog dashboard={{ ...dashboard, charts: kept }} projects={projects} onClose={close} />}
      {dialog === 'rename' && <NameDialog dashboard={dashboard} onClose={close} />}
      {dialog === 'delete' && (
        <FormDialog
          title={`Delete ${dashboard.name}?`}
          description="Only the dashboard is deleted. The measurements of your apps stay."
          submitLabel="Delete dashboard"
          destructive
          canSubmit
          pending={remove.isPending}
          error={remove.error}
          onSubmit={() => remove.mutate()}
          onClose={close}
        />
      )}
    </>
  )
}
