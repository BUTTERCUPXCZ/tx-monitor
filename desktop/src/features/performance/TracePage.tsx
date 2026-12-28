import { useQuery } from '@tanstack/react-query'
import { ArrowLeft } from '@untitledui/icons'
import { Card } from '@/components/app/Card'
import { EventLinks } from '@/components/app/EventLinks'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { RequestLogs } from '@/features/logs/RequestLogs'
import { api } from '@/lib/api'
import { fullTime } from '@/lib/format'
import { ApiError } from '@/lib/native'
import { duration, percent, share } from '@/lib/performance'
import { buildTimeline, describeStep, slowestRow, type TimelineRow } from '@/lib/trace'
import type { Trace } from '@/lib/types'
import { Timeline } from './Timeline'

const MOST_STEPS = 500

const BackLink = () => (
  <Button color="link-gray" iconLeading={ArrowLeft} onPress={() => window.history.back()} className="self-start">Back</Button>
)

/** One request from start to end, across all apps that took part. */
export function TracePage({ traceId }: { traceId: string }) {
  const trace = useQuery({ queryKey: ['performance', 'trace', traceId], queryFn: () => api.trace(traceId) })
  if (trace.isPending) return <Loading>Loading the request…</Loading>
  if (trace.isError) {
    const missing = trace.error instanceof ApiError && trace.error.status === 404
    const error = missing ? new Error('This request was not saved. New requests need a few seconds to appear, and requests older than 7 days are deleted.') : trace.error
    return (
      <>
        <BackLink />
        <ErrorNote error={error} onRetry={() => void trace.refetch()} />
      </>
    )
  }
  return <TraceContent traceId={traceId} trace={trace.data} />
}

function TraceContent({ traceId, trace }: { traceId: string; trace: Trace }) {
  const rows = buildTimeline(trace.steps)
  const slowest = slowestRow(rows)
  const [first] = rows
  if (!first || !slowest) return null
  return (
    <>
      <PageHeader before={<BackLink />} title={first.step.endpoint} description={<Summary first={first} slowest={slowest} />} />
      {trace.errors.length > 0 && (
        <Card title="Errors in this request" description="Open one to see where it happened in the code">
          <EventLinks events={trace.errors} />
        </Card>
      )}
      <Card title="What happened, step by step" description="A bar shows when a step ran and how long. Select a step for its details.">
        <Timeline rows={rows} slowest={slowest} />
        {trace.steps.length === MOST_STEPS && <p className="px-5 pb-4 text-sm text-tertiary">Only the first {MOST_STEPS} steps are shown.</p>}
      </Card>
      <RequestLogs traceId={traceId} hideRequestLink />
    </>
  )
}

function Summary({ first, slowest }: { first: TimelineRow; slowest: TimelineRow }) {
  const total = first.step.durationMs
  return (
    <>
      <p>{fullTime(first.step.startedAt)} · took {duration(total)}{first.step.failed && ' · failed'}</p>
      {slowest !== first && total > 0 && (
        <p className="mt-1">
          Slowest part: <strong className="font-semibold text-primary">{describeStep(slowest.step).title}</strong> with {duration(slowest.ownMs)}
          {slowest.ownMs <= total && ` (${percent(share(slowest.ownMs, total))} of the time)`}
        </p>
      )}
    </>
  )
}
