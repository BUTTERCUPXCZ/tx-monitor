import { useQuery } from '@tanstack/react-query'
import { Card } from '@/components/app/Card'
import { EventLinks } from '@/components/app/EventLinks'
import { ErrorNote } from '@/components/app/Notice'
import { api } from '@/lib/api'
import type { EventDetail } from '@/lib/types'

/** Errors from the same request, such as the backend error behind a failed page. */
export function RelatedErrors({ event }: { event: EventDetail }) {
  const related = useQuery({ queryKey: ['related', event.id], queryFn: () => api.related(event.id), enabled: event.error.traceId !== null })
  if (related.isError) return <ErrorNote error={related.error} onRetry={() => void related.refetch()} />
  if (!related.data?.length) return null
  return (
    <Card title="Connected errors" description="These happened in the same request and may be the real cause">
      <EventLinks events={related.data} />
    </Card>
  )
}
