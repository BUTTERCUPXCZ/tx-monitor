import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { ChartLegend } from '@/components/application/charts/charts-base'
import { Button } from '@/components/base/buttons/button'
import { duration, type Moment, percent, type Range, score } from '@/lib/performance'
import type { Performance } from '@/lib/types'
import { cx } from '@/utils/cx'
import { NumbersTable } from './NumbersTable'
import { APDEX, FAILED, NO_REQUESTS, TIMES, trafficOf } from './series'
import { TimeChart } from './TimeChart'

interface Props {
  data: Performance
  range: Range
  /** "Page loads" or "Requests". */
  things: string
  /** Page loads are only timed, so they never fail. */
  canFail: boolean
  moment: Moment | null
  onSelect: (moment: Moment) => void
}

export function Graphs({ data, range, things, canFail, moment, onSelect }: Props) {
  const [asTable, setAsTable] = useState(false)
  const shared = { points: data.points, stepMs: data.stepSeconds * 1000, range, moment, onSelect }
  const toggle = (
    <Button color="link-gray" onPress={() => setAsTable(!asTable)}>{asTable ? 'Show as graphs' : 'Show as a table'}</Button>
  )
  if (asTable) {
    return (
      <Card title="All numbers" description="Times without requests are left out" actions={toggle}>
        <NumbersTable {...shared} />
      </Card>
    )
  }
  const traffic = trafficOf(range)
  const live = range === 'LIVE'
  const trafficTitle = live ? things : `${things} per minute`
  const time = canFail ? 'Response time' : 'Load time'
  return (
    <div className="flex flex-col gap-2">
      <div className="self-end">{toggle}</div>
      <div className={cx('grid gap-4 @4xl:grid-cols-2', canFail ? '@min-[90rem]:grid-cols-4' : '@6xl:grid-cols-3')}>
        <Card title={time} description="50, 95 and 99 of 100 are faster than these lines">
          <TimeChart {...shared} {...NO_REQUESTS} label={time} series={TIMES} shape="line" format={duration} atLeast={10} />
          <Legend items={TIMES} />
        </Card>
        <Card title={trafficTitle} description={live ? 'In every 2 seconds' : 'How busy the app is'}>
          <TimeChart {...shared} {...NO_REQUESTS} {...traffic} label={trafficTitle} shape={live ? 'bar' : 'line'} />
          <Legend items={traffic.series} />
        </Card>
        <Card title="Apdex" description={`1 is best: all worked within ${duration(data.goalMs)}`}>
          <TimeChart {...shared} {...NO_REQUESTS} label="Apdex" series={APDEX} shape="line" format={score} atLeast={1} />
          <Legend items={APDEX} />
        </Card>
        {canFail && (
          <Card title="Error rate" description="How many of 100 failed">
            <TimeChart {...shared} {...NO_REQUESTS} label="Error rate" series={FAILED} shape="bar" format={percent} atLeast={10} />
            <Legend items={FAILED} />
          </Card>
        )}
      </div>
    </div>
  )
}

const Legend = ({ items }: { items: { name: string; color: string }[] }) => <div className="flex justify-center px-3 pb-4 whitespace-nowrap [&_li]:gap-1.5 [&_li]:text-xs [&_ul]:justify-center [&_ul]:gap-x-3"><ChartLegend items={items} /></div>
