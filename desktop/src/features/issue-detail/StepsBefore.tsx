import { Card } from '@/components/app/Card'
import type { EventDetail } from '@/lib/types'
import { readSteps } from '@/lib/words'

const clock = new Intl.DateTimeFormat(undefined, { timeStyle: 'medium' })

/** The clicks, pages and requests that led to a React error. */
export function StepsBefore({ event }: { event: EventDetail }) {
  const steps = readSteps(event.error.attributes)
  if (steps.length === 0) return null
  return (
    <Card title="What happened before" description="The last things the user did, ending with the error">
      <ol className="border-t border-secondary px-5 py-2 text-sm">
        {steps.map((step, index) => (
          <li key={index} className="flex gap-4 border-b border-secondary py-2">
            <time dateTime={step.time} className="w-24 shrink-0 text-tertiary tabular-nums">{clock.format(new Date(step.time))}</time>
            <span className="min-w-0 text-primary [overflow-wrap:anywhere]"><span className="font-medium">{step.action}</span> {step.text}</span>
          </li>
        ))}
        <li className="flex gap-4 py-2">
          <time dateTime={event.error.occurredAt} className="w-24 shrink-0 text-tertiary tabular-nums">{clock.format(new Date(event.error.occurredAt))}</time>
          <span className="font-semibold text-error-primary">The error happened</span>
        </li>
      </ol>
    </Card>
  )
}
