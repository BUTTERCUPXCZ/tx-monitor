import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { Button } from '@/components/base/buttons/button'
import { fullTime } from '@/lib/format'
import type { EventDetail } from '@/lib/types'
import { splitDetails } from '@/lib/words'

type Row = [string, string | null]

export function EventDetails({ event: { error } }: { event: EventDetail }) {
  const [showTechnical, setShowTechnical] = useState(false)
  const { common, technical } = splitDetails(error.attributes)
  const main: Row[] = [
    ['Time', fullTime(error.occurredAt)],
    ['Full message', error.message],
    ...common,
    ['Environment', error.environment],
    ['App version', error.release],
  ]
  const rest: Row[] = [['Service name', error.serviceName], ['Trace ID', error.traceId], ...technical]
  return (
    <Card title="More about this error" description="Private data was removed before saving">
      <Rows rows={main} />
      <div className="px-5 pt-2 pb-4">
        <Button color="secondary" aria-expanded={showTechnical} onPress={() => setShowTechnical(!showTechnical)}>
          {showTechnical ? 'Hide technical details' : 'Show technical details'}
        </Button>
      </div>
      {showTechnical && <Rows rows={rest} />}
    </Card>
  )
}

const Rows = ({ rows }: { rows: Row[] }) => (
  <dl className="border-t border-secondary px-5 py-2 text-sm">
    {rows.map(([name, value]) => value && (
      <div key={name} className="grid gap-x-4 border-b border-secondary py-2 last:border-b-0 sm:grid-cols-[12rem_minmax(0,1fr)]">
        <dt className="text-tertiary [overflow-wrap:anywhere]">{name}</dt>
        <dd className="text-primary [overflow-wrap:anywhere]">{value}</dd>
      </div>
    ))}
  </dl>
)
