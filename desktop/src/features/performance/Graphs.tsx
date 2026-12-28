import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { ChartLegend } from '@/components/application/charts/charts-base'
import { Button } from '@/components/base/buttons/button'
import { duration, type Moment, percent, type Range, rate } from '@/lib/performance'
import type { Performance } from '@/lib/types'
import { cx } from '@/utils/cx'
import { NumbersTable } from './NumbersTable'
import { FAILED, NO_REQUESTS, PER_MINUTE, TIMES } from './series'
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
  return (
    <>
      <Card
        title={canFail ? 'Response time' : 'Load time'}
        description="Half are faster than “Typical”. 95 of 100 are faster than “Slow”."
        actions={<div className="flex flex-wrap items-center gap-5"><ChartLegend items={TIMES} />{toggle}</div>}
      >
        <TimeChart {...shared} {...NO_REQUESTS} label={canFail ? 'Response time' : 'Load time'} series={TIMES} shape="line" format={duration} atLeast={10} />
      </Card>
      <div className={cx('grid gap-5', canFail && 'lg:grid-cols-2')}>
        <Card title={`${things} per minute`} description="How busy the app is">
          <TimeChart {...shared} {...NO_REQUESTS} label={`${things} per minute`} series={PER_MINUTE} shape="bar" format={rate} atLeast={1} />
        </Card>
        {canFail && (
          <Card title="Error rate" description="How many of 100 failed">
            <TimeChart {...shared} {...NO_REQUESTS} label="Error rate" series={FAILED} shape="bar" format={percent} atLeast={10} />
          </Card>
        )}
      </div>
    </>
  )
}
