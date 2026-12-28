import { Table } from '@/components/application/table/table'
import { duration, type Moment, momentText, percent, type Range, rate, score, share } from '@/lib/performance'
import type { PerformancePoint } from '@/lib/types'

interface Props {
  points: PerformancePoint[]
  stepMs: number
  range: Range
  onSelect: (moment: Moment) => void
}

/** The same numbers as the graphs, for reading, screen readers and the keyboard. */
export function NumbersTable({ points, stepMs, range, onSelect }: Props) {
  const rows = points
    .filter((point) => point.count > 0)
    .map((point) => ({ ...point, id: Date.parse(point.time) }))
    .reverse()
  return (
    <div className="max-h-120 overflow-y-auto">
      <Table aria-label="Performance over time" onRowAction={(key) => onSelect({ from: Number(key), to: Number(key) + stepMs })}>
        <Table.Header>
          <Table.Head isRowHeader label="Time" className="w-full" />
          <Table.Head label="Typical" />
          <Table.Head label="Slow" />
          <Table.Head label="Slowest" />
          <Table.Head label="Apdex" />
          <Table.Head label="Per minute" />
          <Table.Head label="Failed" />
        </Table.Header>
        <Table.Body items={rows}>
          {(row) => (
            <Table.Row id={row.id} className="cursor-pointer tabular-nums">
              <Table.Cell className="whitespace-nowrap">{momentText({ from: row.id, to: row.id + stepMs }, range)}</Table.Cell>
              <Table.Cell>{duration(row.typicalMs ?? 0)}</Table.Cell>
              <Table.Cell>{duration(row.slowMs ?? 0)}</Table.Cell>
              <Table.Cell>{duration(row.slowestMs ?? 0)}</Table.Cell>
              <Table.Cell>{score(row.apdex ?? 0)}</Table.Cell>
              <Table.Cell>{rate(row.perMinute)}</Table.Cell>
              <Table.Cell>{percent(share(row.failed, row.count))}</Table.Cell>
            </Table.Row>
          )}
        </Table.Body>
      </Table>
    </div>
  )
}
