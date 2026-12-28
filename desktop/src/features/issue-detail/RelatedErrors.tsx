import { useQuery } from '@tanstack/react-query'
import { ChevronRight } from '@untitledui/icons'
import { Button as AriaButton } from 'react-aria-components'
import { Card } from '@/components/app/Card'
import { ErrorNote } from '@/components/app/Notice'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import type { EventDetail, EventSummary } from '@/lib/types'
import { readableTitle } from '@/lib/words'

/** Errors from the same request, such as the backend error behind a failed page. */
export function RelatedErrors({ event }: { event: EventDetail }) {
  const related = useQuery({ queryKey: ['related', event.id], queryFn: () => api.related(event.id), enabled: event.error.traceId !== null })
  if (related.isError) return <ErrorNote error={related.error} onRetry={() => void related.refetch()} />
  if (!related.data?.length) return null
  return (
    <Card title="Connected errors" description="These happened in the same request and may be the real cause">
      <ul className="px-2 pb-2">
        {related.data.map((other) => <li key={other.id}><RelatedLink event={other} /></li>)}
      </ul>
    </Card>
  )
}

function RelatedLink({ event }: { event: EventSummary }) {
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
