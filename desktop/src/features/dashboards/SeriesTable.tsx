import { Table } from '@/components/application/table/table'
import type { Series } from '@/features/performance/TimeChart'
import { momentText, type Range } from '@/lib/performance'

interface Props<T> {
  points: T[]
  series: readonly Series<T>[]
  isEmpty: (point: T) => boolean
  format: (value: number) => string
  range: Range
  stepMs: number
}

/** The numbers of one graph, newest first. */
export function SeriesTable<T extends { time: string }>({ points, series, isEmpty, format, range, stepMs }: Props<T>) {
  const rows = points.filter((point) => !isEmpty(point)).map((point) => ({ id: Date.parse(point.time), point })).reverse()
  return (
    <div className="max-h-59 overflow-y-auto">
      <Table aria-label="Numbers over time">
        <Table.Header>
          <Table.Head isRowHeader label="Time" className="w-full" />
          {series.map(({ name }) => <Table.Head key={name} id={name || 'value'} label={name || 'Value'} />)}
        </Table.Header>
        <Table.Body items={rows}>
          {({ id, point }) => (
            <Table.Row id={id} className="tabular-nums">
              <Table.Cell className="whitespace-nowrap">{momentText({ from: id, to: id + stepMs }, range)}</Table.Cell>
              {series.map(({ name, value }) => <Table.Cell key={name} className="whitespace-nowrap">{format(value(point) ?? 0)}</Table.Cell>)}
            </Table.Row>
          )}
        </Table.Body>
      </Table>
    </div>
  )
}
