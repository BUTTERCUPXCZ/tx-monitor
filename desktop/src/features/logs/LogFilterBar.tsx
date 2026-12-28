import { SearchLg } from '@untitledui/icons'
import { type Choice, ChoiceSelect } from '@/components/app/ChoiceSelect'
import { Button } from '@/components/base/buttons/button'
import { Input } from '@/components/base/input/input'
import { DEFAULT_LOG_FILTERS, isLogsNarrowed, type LogFilters } from '@/lib/log-query'
import type { Project } from '@/lib/types'

const LEVELS: Choice[] = [
  { value: '', label: 'All levels' },
  { value: 'INFO', label: 'Info and above' },
  { value: 'WARNING', label: 'Warnings and errors' },
  { value: 'ERROR', label: 'Only errors' },
]
const RANGES: Choice[] = [
  { value: 'HOUR', label: 'Last hour' },
  { value: 'DAY', label: 'Last 24 hours' },
  { value: 'WEEK', label: 'Last 7 days' },
]

interface Props {
  filters: LogFilters
  projects: Project[]
  onChange: (filters: LogFilters) => void
}

export function LogFilterBar({ filters, projects, onChange }: Props) {
  const set = (name: keyof LogFilters) => (value: string) => onChange({ ...filters, [name]: value })
  const apps = [{ value: '', label: 'All apps' }, ...projects.map(({ id, name }) => ({ value: String(id), label: name }))]
  return (
    <div role="search" className="flex flex-wrap items-center gap-2">
      <div className="min-w-60 flex-1">
        <Input
          type="search"
          icon={SearchLg}
          aria-label="Search logs"
          placeholder="Search in the text of the logs"
          maxLength={200}
          value={filters.search}
          onChange={(event) => set('search')(event.target.value)}
          className="text-sm"
        />
      </div>
      <ChoiceSelect label="App" value={filters.projectId} onChange={set('projectId')} choices={apps} className="w-48" />
      <ChoiceSelect label="Level" value={filters.level} onChange={set('level')} choices={LEVELS} className="w-48" />
      <ChoiceSelect label="Period" value={filters.range} onChange={set('range')} choices={RANGES} className="w-40" />
      {isLogsNarrowed(filters) && (
        <Button color="tertiary" onPress={() => onChange({ ...DEFAULT_LOG_FILTERS, range: filters.range })}>Clear</Button>
      )}
    </div>
  )
}
