import { Table } from '@/components/application/table/table'
import { Badge } from '@/components/base/badges/badges'
import { navigate } from '@/hooks/use-route'
import { formatCount, fullTime } from '@/lib/format'
import { duration } from '@/lib/performance'
import type { TraceSummary } from '@/lib/types'

export const TraceTable = ({ traces }: { traces: TraceSummary[] }) => {
  // The same request can arrive twice in one app, so its id alone is not unique.
  const rows = traces.map((trace) => ({ ...trace, id: `${trace.traceId} ${trace.startedAt}` }))
  return (
    <Table size="sm" aria-label="Requests" onRowAction={(key) => navigate({ view: 'trace', traceId: String(key).slice(0, 32) })}>
      <Table.Header>
        <Table.Head isRowHeader label="Request" className="w-full" />
        <Table.Head label="Started" />
        <Table.Head label="Took" />
        <Table.Head label="Steps" />
        <Table.Head label="Result" />
      </Table.Header>
      <Table.Body items={rows}>
        {(row) => (
          <Table.Row id={row.id} className="h-14 cursor-pointer tabular-nums [&>td]:py-2 [&>td]:whitespace-nowrap">
            <Table.Cell className="max-w-0 min-w-60">
              <span className="block truncate font-medium text-primary">{row.endpoint}</span>
              <span className="block truncate">{row.apps.join(' · ')}</span>
            </Table.Cell>
            <Table.Cell>{fullTime(row.startedAt)}</Table.Cell>
            <Table.Cell className="font-semibold text-primary">{duration(row.durationMs)}</Table.Cell>
            <Table.Cell>{formatCount(row.steps)}</Table.Cell>
            <Table.Cell><Result trace={row} /></Table.Cell>
          </Table.Row>
        )}
      </Table.Body>
    </Table>
  )
}

function Result({ trace: { failed, status, failedSteps } }: { trace: TraceSummary }) {
  if (failed) return <Badge color="error">{status ? `Failed (${status})` : 'Failed'}</Badge>
  if (failedSteps > 0) return <Badge color="warning">{failedSteps === 1 ? '1 failed step' : `${formatCount(failedSteps)} failed steps`}</Badge>
  return <Badge color="success">Worked</Badge>
}
