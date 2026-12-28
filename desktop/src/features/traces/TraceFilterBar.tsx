import { SearchLg } from '@untitledui/icons'
import { type Choice, ChoiceSelect } from '@/components/app/ChoiceSelect'
import { Button } from '@/components/base/buttons/button'
import { Input } from '@/components/base/input/input'
import { DEFAULT_TRACE_FILTERS, isTracesNarrowed, type TraceFilters } from '@/lib/trace-query'
import type { Project } from '@/lib/types'

const TIMES: Choice[] = [
  { value: '', label: 'Any time' },
  { value: '100', label: '100 ms or more' },
  { value: '500', label: '500 ms or more' },
  { value: '1000', label: '1 s or more' },
  { value: '5000', label: '5 s or more' },
]
const RANGES: Choice[] = [
  { value: 'HOUR', label: 'Last hour' },
  { value: 'DAY', label: 'Last 24 hours' },
  { value: 'WEEK', label: 'Last 7 days' },
]
const ORDERS: Choice[] = [
  { value: 'new', label: 'Newest first' },
  { value: 'slow', label: 'Slowest first' },
]

interface Props {
  filters: TraceFilters
  projects: Project[]
  onChange: (filters: TraceFilters) => void
}

export function TraceFilterBar({ filters, projects, onChange }: Props) {
  const set = (name: 'search' | 'projectId' | 'minMs' | 'range') => (value: string) => onChange({ ...filters, [name]: value })
  const apps = [{ value: '', label: 'All apps' }, ...projects.map(({ id, name }) => ({ value: String(id), label: name }))]
  const { range, slowestFirst, failedOnly } = filters
  return (
    <div role="search" className="flex flex-wrap items-center gap-2">
      <div className="min-w-60 flex-1">
        <Input
          type="search"
          icon={SearchLg}
          aria-label="Search requests"
          placeholder="Address or trace ID"
          maxLength={200}
          value={filters.search}
          onChange={(event) => set('search')(event.target.value)}
          className="text-sm"
        />
      </div>
      <ChoiceSelect label="App" value={filters.projectId} onChange={set('projectId')} choices={apps} className="w-48" />
      <ChoiceSelect label="Time it took" value={filters.minMs} onChange={set('minMs')} choices={TIMES} className="w-44" />
      <ChoiceSelect label="Period" value={range} onChange={set('range')} choices={RANGES} className="w-40" />
      <ChoiceSelect label="Order" value={slowestFirst ? 'slow' : 'new'} onChange={(order) => onChange({ ...filters, slowestFirst: order === 'slow' })} choices={ORDERS} className="w-40" />
      <Button color={failedOnly ? 'primary' : 'secondary'} aria-pressed={failedOnly} onPress={() => onChange({ ...filters, failedOnly: !failedOnly })}>Only failed</Button>
      {isTracesNarrowed(filters) && <Button color="tertiary" onPress={() => onChange({ ...DEFAULT_TRACE_FILTERS, range, slowestFirst })}>Clear</Button>}
    </div>
  )
}
