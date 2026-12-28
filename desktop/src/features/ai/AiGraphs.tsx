import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { ChartLegend } from '@/components/application/charts/charts-base'
import { Button } from '@/components/base/buttons/button'
import { SeriesTable } from '@/features/dashboards/SeriesTable'
import { type Series, TimeChart } from '@/features/performance/TimeChart'
import { formatCount } from '@/lib/format'
import { duration, type Range } from '@/lib/performance'
import type { AiOverview } from '@/lib/types'

type Point = AiOverview['points'][number]

const TOKENS: Series<Point>[] = [
  { name: 'Sent', color: 'var(--chart-main)', value: ({ numbers }) => numbers.inputTokens },
  { name: 'Received', color: 'var(--chart-second)', value: ({ numbers }) => numbers.outputTokens },
]
const TIMES: Series<Point>[] = [
  { name: 'Slow', color: 'var(--chart-second)', value: ({ numbers }) => numbers.slowMs },
  { name: 'Typical', color: 'var(--chart-main)', value: ({ numbers }) => numbers.typicalMs },
]
const CALLS: Series<Point>[] = [
  { name: 'Calls', color: 'var(--chart-main)', value: ({ numbers }) => numbers.count },
  { name: 'Failed', color: 'var(--chart-failed)', value: ({ numbers }) => numbers.failed },
]

const GRAPHS = [
  { title: 'Tokens', help: 'Sent to the models and received from them', series: TOKENS, shape: 'bar', format: formatCount, atLeast: 10 },
  { title: 'Answer time', help: '95 of 100 calls are faster than “Slow”', series: TIMES, shape: 'line', format: duration, atLeast: 10 },
  { title: 'Calls', help: 'How many, and how many of them failed', series: CALLS, shape: 'bar', format: formatCount, atLeast: 4 },
] as const

export function AiGraphs({ data, range }: { data: AiOverview; range: Range }) {
  const [asTable, setAsTable] = useState(false)
  const shared = {
    points: data.points,
    range,
    stepMs: data.stepSeconds * 1_000,
    isEmpty: ({ numbers }: Point) => numbers.count === 0,
    emptyText: 'No calls',
  }
  return (
    <>
      <Button color="link-gray" className="self-start" onPress={() => setAsTable(!asTable)}>{asTable ? 'Show as graphs' : 'Show graphs as tables'}</Button>
      <div className="grid gap-4 @4xl:grid-cols-2 @6xl:grid-cols-3">
        {GRAPHS.map(({ title, help, ...graph }) => (
          <Card key={title} title={title} description={help} actions={<ChartLegend items={graph.series} />}>
            {asTable ? <SeriesTable {...shared} {...graph} /> : <TimeChart {...shared} {...graph} label={title} />}
          </Card>
        ))}
      </div>
    </>
  )
}
