import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { FormDialog } from '@/components/app/FormDialog'
import { api } from '@/lib/api'
import { chartWords, knownFirst } from '@/lib/metrics'
import type { Chart, Dashboard, Project } from '@/lib/types'

const PERFORMANCE_TYPES = ['RESPONSE_TIME', 'REQUESTS', 'ERROR_RATE'] as const

const keyOf = ({ projectId, type, metric }: Chart) => `${projectId} ${type} ${metric ?? ''}`

interface Props {
  dashboard: Dashboard
  projects: Project[]
  onClose: () => void
}

export function AddChartDialog({ dashboard, projects, onClose }: Props) {
  const [projectId, setProjectId] = useState(String(projects[0]?.id))
  const [wanted, setWanted] = useState('')
  const client = useQueryClient()
  const project = projects.find(({ id }) => String(id) === projectId)
  const names = useQuery({ queryKey: ['metrics', Number(projectId)], queryFn: () => api.metricNames(Number(projectId)) })
  const add = useMutation({
    mutationFn: (chart: Chart) => api.updateDashboard({ ...dashboard, charts: [...dashboard.charts, chart] }),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['dashboards'] })
      onClose()
    },
  })
  const present = new Set(dashboard.charts.map(keyOf))
  const charts: Chart[] = [
    ...PERFORMANCE_TYPES.map((type) => ({ projectId: Number(projectId), type, metric: null })),
    ...knownFirst((names.data ?? []).map(({ name }) => name)).map((name) => ({ projectId: Number(projectId), type: 'METRIC' as const, metric: name })),
  ].filter((chart) => !present.has(keyOf(chart)))
  const selected = charts.find((chart) => keyOf(chart) === wanted) ?? charts[0]
  const label = (chart: Chart) => {
    const { title } = chartWords(chart, project?.platform ?? 'REACT')
    return chart.metric && chart.metric !== title ? `${title} (${chart.metric})` : title
  }
  return (
    <FormDialog
      title="Add a graph"
      description={`It is added to ${dashboard.name}.`}
      submitLabel="Add graph"
      canSubmit={selected !== undefined}
      pending={add.isPending}
      error={add.error ?? names.error}
      onSubmit={() => selected && add.mutate(selected)}
      onClose={onClose}
    >
      <ChoiceSelect label="App" showLabel value={projectId} onChange={setProjectId} choices={projects.map(({ id, name }) => ({ value: String(id), label: name }))} />
      {selected ? (
        <ChoiceSelect label="What to show" showLabel value={keyOf(selected)} onChange={setWanted} choices={charts.map((chart) => ({ value: keyOf(chart), label: label(chart) }))} />
      ) : (
        <p className="text-sm text-tertiary">This dashboard already has every graph of this app.</p>
      )}
    </FormDialog>
  )
}
