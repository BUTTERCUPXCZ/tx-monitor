import { useQuery } from '@tanstack/react-query'
import { FilterLines, SearchLg } from '@untitledui/icons'
import { useState } from 'react'
import { type Choice, ChoiceSelect } from '@/components/app/ChoiceSelect'
import { Button } from '@/components/base/buttons/button'
import { Input } from '@/components/base/input/input'
import { api } from '@/lib/api'
import { DEFAULT_FILTERS, type IssueFilters, isNarrowed } from '@/lib/issue-query'

const SIDES: Choice[] = [
  { value: '', label: 'Frontend and backend' },
  { value: 'FRONTEND', label: 'Frontend' },
  { value: 'BACKEND', label: 'Backend' },
]
const LEVELS: Choice[] = [
  { value: '', label: 'Any' },
  { value: 'FATAL', label: 'Fatal' },
  { value: 'ERROR', label: 'Error' },
  { value: 'WARNING', label: 'Warning' },
  { value: 'INFO', label: 'Info' },
]
const ORDERS: Choice[] = [
  { value: 'LAST_SEEN', label: 'Happened last' },
  { value: 'FIRST_SEEN', label: 'Newest issue' },
  { value: 'EVENTS', label: 'Happens most' },
]

const withAny = (values: string[] = []): Choice[] => [{ value: '', label: 'Any' }, ...values.map((value) => ({ value, label: value }))]

interface Props {
  filters: IssueFilters
  onChange: (filters: IssueFilters) => void
}

/** Search and project are always visible. The rest opens on request. */
export function IssueFilterBar({ filters, onChange }: Props) {
  const hidden = [filters.side, filters.level, filters.environment, filters.release].filter(Boolean).length
  const [open, setOpen] = useState(hidden > 0)
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const options = useQuery({ queryKey: ['filters'], queryFn: api.filters, enabled: open })
  const set = (name: keyof IssueFilters) => (value: string) => onChange({ ...filters, [name]: value, page: 0 })
  const projectChoices = [
    { value: '', label: 'All projects' },
    ...(projects.data ?? []).map((project) => ({ value: String(project.id), label: project.name })),
  ]
  return (
    <div role="search" className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <div className="min-w-60 flex-1">
          <Input
            type="search"
            icon={SearchLg}
            aria-label="Search issues"
            placeholder="Search for an error message or file"
            value={filters.search}
            onChange={(event) => set('search')(event.target.value)}
            className="text-sm"
          />
        </div>
        <ChoiceSelect label="Project" value={filters.projectId} onChange={set('projectId')} choices={projectChoices} className="w-48" />
        <Button color="secondary" iconLeading={FilterLines} aria-expanded={open} onPress={() => setOpen(!open)}>
          {hidden > 0 ? `Filters (${hidden})` : 'Filters'}
        </Button>
        {isNarrowed(filters) && (
          <Button color="tertiary" onPress={() => onChange({ ...DEFAULT_FILTERS, status: filters.status, sort: filters.sort })}>Clear</Button>
        )}
      </div>
      {open && (
        <div className="grid grid-cols-2 gap-3 rounded-xl bg-primary p-4 ring-1 ring-secondary lg:grid-cols-5">
          <ChoiceSelect showLabel label="Where" value={filters.side} onChange={set('side')} choices={SIDES} />
          <ChoiceSelect showLabel label="How serious" value={filters.level} onChange={set('level')} choices={LEVELS} />
          <ChoiceSelect showLabel label="Environment" value={filters.environment} onChange={set('environment')} choices={withAny(options.data?.environments)} />
          <ChoiceSelect showLabel label="App version" value={filters.release} onChange={set('release')} choices={withAny(options.data?.releases)} />
          <ChoiceSelect showLabel label="Show first" value={filters.sort} onChange={set('sort')} choices={ORDERS} />
        </div>
      )}
    </div>
  )
}
