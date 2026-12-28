import { useState } from 'react'
import type { SortDescriptor } from 'react-aria-components'
import { Table } from '@/components/application/table/table'
import { Badge } from '@/components/base/badges/badges'
import { navigate } from '@/hooks/use-route'
import { type AppColumn, type AppPerformance, appValue, sortApps } from '@/lib/app-list'
import { PLATFORM_NAMES } from '@/lib/format'
import { duration, percent, perSecond, score } from '@/lib/performance'

const COLUMNS: Record<AppColumn, { label: string; format: (value: number) => string }> = {
  slowest: { label: 'P99 latency', format: duration },
  failed: { label: 'Error rate', format: percent },
  perSecond: { label: 'Requests per second', format: perSecond },
  apdex: { label: 'Apdex', format: score },
}
const IDS = Object.keys(COLUMNS) as AppColumn[]

export function AppsTable({ apps }: { apps: AppPerformance[] }) {
  const [sort, setSort] = useState<SortDescriptor>({ column: 'slowest', direction: 'descending' })
  return (
    <Table
      size="sm"
      aria-label="Apps"
      sortDescriptor={sort}
      onSortChange={(next) => setSort(next.column === sort.column || next.column === 'name' ? next : { ...next, direction: 'descending' })}
      onRowAction={(key) => navigate({ view: 'performance', id: Number(key) })}
    >
      <Table.Header>
        <Table.Head id="name" allowsSorting isRowHeader label="Name" className="w-full" />
        {IDS.map((id) => <Table.Head key={id} id={id} allowsSorting label={COLUMNS[id].label} />)}
      </Table.Header>
      <Table.Body>
        {sortApps(apps, sort.column as AppColumn | 'name', sort.direction === 'descending').map((app) => (
          <Table.Row key={app.projectId} id={app.projectId} className="h-14 cursor-pointer tabular-nums [&>td]:py-2 [&>td]:whitespace-nowrap">
            <Table.Cell className="max-w-0 min-w-48">
              <span className="flex items-center gap-2">
                <span className="truncate font-medium text-primary">{app.name}</span>
                {app.count === 0 && <Badge color="gray">No data</Badge>}
              </span>
              <span className="block truncate">{PLATFORM_NAMES[app.platform]}{app.kind === 'PAGE' && ' · measured by page loads'}</span>
            </Table.Cell>
            {IDS.map((id) => {
              const value = appValue(app, id)
              return <Table.Cell key={id}>{value === null ? '–' : COLUMNS[id].format(value)}</Table.Cell>
            })}
          </Table.Row>
        ))}
      </Table.Body>
    </Table>
  )
}
