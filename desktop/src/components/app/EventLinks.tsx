import { ChevronRight } from '@untitledui/icons'
import { Button as AriaButton } from 'react-aria-components'
import { navigate } from '@/hooks/use-route'
import type { EventSummary } from '@/lib/types'
import { readableTitle } from '@/lib/words'

/** Errors that lead to their issues. */
export const EventLinks = ({ events }: { events: EventSummary[] }) => (
  <ul className="px-2 pb-2">
    {events.map((event) => <li key={event.id}><EventLink event={event} /></li>)}
  </ul>
)

function EventLink({ event }: { event: EventSummary }) {
  const { issueId } = event
  return (
    <AriaButton
      isDisabled={issueId === null}
      onPress={() => issueId !== null && navigate({ view: 'issue', id: issueId })}
      className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left text-sm outline-focus-ring hover:bg-primary_hover focus-visible:outline-2 focus-visible:-outline-offset-2"
    >
      <span className="min-w-0 flex-1">
        <span className="block truncate font-semibold text-primary">{event.message ? readableTitle(event.message, event.exceptionType) : event.exceptionType}</span>
        <span className="block truncate text-tertiary">{[event.projectName, event.message && event.exceptionType].filter(Boolean).join(' · ')}</span>
      </span>
      <ChevronRight aria-hidden className="size-5 shrink-0 text-fg-quaternary" />
    </AriaButton>
  )
}
