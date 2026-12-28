import { useInfiniteQuery, useQuery } from '@tanstack/react-query'
import { Clock } from '@untitledui/icons'
import { useState } from 'react'
import { Button as AriaButton } from 'react-aria-components'
import { Card } from '@/components/app/Card'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { Button } from '@/components/base/buttons/button'
import { RequestLogs } from '@/features/logs/RequestLogs'
import { navigate } from '@/hooks/use-route'
import { api, EVENTS_PER_LOAD } from '@/lib/api'
import { fullTime } from '@/lib/format'
import type { EventSummary } from '@/lib/types'
import { cx } from '@/utils/cx'
import { EventDetails } from './EventDetails'
import { RelatedErrors } from './RelatedErrors'
import { StackTrace } from './StackTrace'
import { StepsBefore } from './StepsBefore'

/** One error of the issue in detail, next to the list of all its errors. */
export function EventsSection({ issueId, total }: { issueId: number; total: number }) {
  const [chosenId, setChosenId] = useState<number | null>(null)
  const events = useInfiniteQuery({
    queryKey: ['events', issueId],
    queryFn: ({ pageParam }) => api.events(issueId, pageParam),
    initialPageParam: undefined as number | undefined,
    getNextPageParam: (page) => (page.length === EVENTS_PER_LOAD ? page.at(-1)?.id : undefined),
  })

  if (events.isPending) return <Loading>Loading errors…</Loading>
  if (events.isError) return <ErrorNote error={events.error} onRetry={() => void events.refetch()} />
  const all = events.data.pages.flat()
  const shownId = chosenId ?? all[0]?.id
  if (shownId === undefined) {
    return <p className="text-md text-tertiary">The details of these errors were old and were deleted. Only the count is kept.</p>
  }
  return (
    <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,1fr)_18rem]">
      <EventView id={shownId} />
      <Card title="Every time it happened" description="Select one to see its details">
        <ul className="max-h-120 overflow-y-auto px-2 pb-2">
          {all.map((event) => (
            <li key={event.id}><EventLink event={event} current={event.id === shownId} onPress={() => setChosenId(event.id)} /></li>
          ))}
        </ul>
        {events.hasNextPage && (
          <div className="px-4 pb-4">
            <Button color="secondary" className="w-full" isLoading={events.isFetchingNextPage} onPress={() => void events.fetchNextPage()}>Load more</Button>
          </div>
        )}
        {!events.hasNextPage && all.length < total && <p className="px-5 pb-4 text-sm text-tertiary">Older ones are counted, but their details are no longer saved.</p>}
      </Card>
    </div>
  )
}

const EventLink = ({ event, current, onPress }: { event: EventSummary; current: boolean; onPress: () => void }) => (
  <AriaButton
    onPress={onPress}
    aria-current={current ? 'true' : undefined}
    className={cx(
      'block w-full rounded-lg px-3 py-2 text-left text-sm outline-focus-ring hover:bg-primary_hover focus-visible:outline-2 focus-visible:-outline-offset-2',
      current && 'bg-secondary',
    )}
  >
    <span className={cx('block text-secondary', current && 'font-semibold text-brand-primary')}>{fullTime(event.occurredAt)}</span>
    <span className="block truncate text-tertiary">{[event.environment, event.release].filter(Boolean).join(' · ') || 'No environment set'}</span>
  </AriaButton>
)

/** Leads from an error to everything that happened in its request. */
function RequestLink({ traceId }: { traceId: string | null }) {
  if (!traceId) return null
  return (
    <Button color="secondary" iconLeading={Clock} className="self-start" onPress={() => navigate({ view: 'trace', traceId })}>
      See the whole request
    </Button>
  )
}

function EventView({ id }: { id: number }) {
  const event = useQuery({ queryKey: ['event', id], queryFn: () => api.event(id), staleTime: Infinity })
  if (event.isPending) return <Loading>Loading the error…</Loading>
  if (event.isError) return <ErrorNote error={event.error} onRetry={() => void event.refetch()} />
  return (
    <div className="grid min-w-0 items-start gap-4 @min-[90rem]:grid-cols-2">
      <div className="flex min-w-0 flex-col gap-4">
        <StackTrace key={id} event={event.data} />
        <RequestLink traceId={event.data.error.traceId} />
        <RelatedErrors event={event.data} />
        {event.data.error.traceId && <RequestLogs traceId={event.data.error.traceId} hideRequestLink />}
      </div>
      <div className="flex min-w-0 flex-col gap-4">
        <StepsBefore event={event.data} />
        <EventDetails event={event.data} />
      </div>
    </div>
  )
}
