import { useState } from 'react'
import type { SortDescriptor } from 'react-aria-components'
import { Card } from '@/components/app/Card'
import { Table } from '@/components/application/table/table'
import { formatCount } from '@/lib/format'
import { duration, percent, share } from '@/lib/performance'
import type { EndpointNumbers } from '@/lib/types'
import { cx } from '@/utils/cx'

const MOST = 100

const COLUMNS = {
  typical: { label: 'Typical (p50)', value: (row: EndpointNumbers) => row.typicalMs, format: duration },
  slow: { label: 'Slow (p95)', value: (row: EndpointNumbers) => row.slowMs, format: duration },
  slowest: { label: 'Slowest (p99)', value: (row: EndpointNumbers) => row.slowestMs, format: duration },
  count: { label: 'Calls', value: (row: EndpointNumbers) => row.count, format: formatCount },
  failed: { label: 'Failed', value: (row: EndpointNumbers) => share(row.failed, row.count), format: percent },
}
type Column = keyof typeof COLUMNS

interface Props {
  title: string
  /** Page loads are only timed, so they never fail. */
  canFail: boolean
  endpoints: EndpointNumbers[]
  selected: string | null
  onSelect: (endpoint: string | null) => void
}

export function KeyOperations({ title, canFail, endpoints, selected, onSelect }: Props) {
  const [sort, setSort] = useState<SortDescriptor>({ column: 'slow', direction: 'descending' })
  const columns = (Object.keys(COLUMNS) as Column[]).filter((id) => canFail || id !== 'failed')
  return (
    <Card title={title} description="Select a heading to sort, or a row to see only its requests">
      <div className="max-h-120 overflow-y-auto @min-[90rem]:max-h-56">
        <Table
          size="sm"
          aria-label={title}
          sortDescriptor={sort}
          onSortChange={(next) => setSort(next.column === sort.column || next.column === 'name' ? next : { ...next, direction: 'descending' })}
          onRowAction={(key) => onSelect(key === selected ? null : String(key))}
        >
          <Table.Header>
            <Table.Head id="name" allowsSorting isRowHeader label="Name" className="w-full" />
            {columns.map((id) => <Table.Head key={id} id={id} allowsSorting label={COLUMNS[id].label} />)}
          </Table.Header>
          <Table.Body>
            {sorted(endpoints, sort).map((row) => (
              <Table.Row key={row.endpoint} id={row.endpoint} className={cx('h-11 cursor-pointer tabular-nums [&>td]:whitespace-nowrap', row.endpoint === selected && 'bg-secondary')}>
                <Table.Cell className="max-w-0 min-w-60 truncate py-2 font-medium text-primary">{row.endpoint}</Table.Cell>
                {columns.map((id) => <Table.Cell key={id} className="py-2">{COLUMNS[id].format(COLUMNS[id].value(row))}</Table.Cell>)}
              </Table.Row>
            ))}
          </Table.Body>
        </Table>
      </div>
      {endpoints.length === MOST && <p className="px-5 py-3 text-sm text-tertiary">Only the {MOST} slowest are shown.</p>}
    </Card>
  )
}

function sorted(rows: EndpointNumbers[], { column, direction }: SortDescriptor): EndpointNumbers[] {
  const sign = direction === 'ascending' ? 1 : -1
  const value = COLUMNS[column as Column]?.value
  return [...rows].sort((a, b) => sign * (value ? value(a) - value(b) : a.endpoint.localeCompare(b.endpoint)))
}
