import { useQuery } from '@tanstack/react-query'
import { ArrowLeft } from '@untitledui/icons'
import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { EventLinks } from '@/components/app/EventLinks'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Tabs } from '@/components/application/tabs/tabs'
import { Button } from '@/components/base/buttons/button'
import { RequestLogs } from '@/features/logs/RequestLogs'
import { api } from '@/lib/api'
import { ApiError } from '@/lib/native'
import { duration, percent, share } from '@/lib/performance'
import { appColors, buildTimeline, describeStep, slowestRow, traceLength, type TimelineRow } from '@/lib/trace'
import type { Trace } from '@/lib/types'
import { cx } from '@/utils/cx'
import { StepDetails } from './StepDetails'
import { Timeline } from './Timeline'
import { TraceHeader } from './TraceHeader'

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
  const [selectedId, setSelectedId] = useState(slowest?.step.spanId)
  const selected = rows.find(({ step }) => step.spanId === selectedId) ?? slowest
  const [first] = rows
  if (!first || !slowest || !selected) return null
  const colors = appColors(trace.steps)
  const totalMs = traceLength(trace.steps)
  const startMs = Math.min(...trace.steps.map((step) => Date.parse(step.startedAt)))
  return (
    <>
      <PageHeader before={<BackLink />} title={first.step.endpoint} description={<Summary first={first} slowest={slowest} />} />
      <TraceHeader traceId={traceId} rows={rows} colors={colors} totalMs={totalMs} />
      <Tabs>
        <Tabs.List type="underline" aria-label="Parts of the request" className="mb-4">
          <Tabs.Item id="steps">Steps</Tabs.Item>
          <Tabs.Item id="errors" badge={trace.errors.length}>Errors</Tabs.Item>
          <Tabs.Item id="logs">Logs</Tabs.Item>
        </Tabs.List>
        <Tabs.Panel id="steps" className="grid items-start gap-4 lg:grid-cols-[minmax(0,1fr)_20rem]">
          <section aria-label="Steps" className={PANEL}>
            <Timeline rows={rows} slowest={slowest} selected={selected} colors={colors} totalMs={totalMs} onSelect={(row) => setSelectedId(row.step.spanId)} />
            {trace.steps.length === MOST_STEPS && <p className="px-5 pb-4 text-sm text-tertiary">Only the first {MOST_STEPS} steps are shown.</p>}
          </section>
          <aside aria-label="Step details" className={cx(PANEL, 'sticky top-4 hidden max-h-[calc(100svh-6rem)] overflow-y-auto lg:block')}>
            <StepDetails row={selected} color={colors.get(selected.step.projectId)} startMs={startMs} />
          </aside>
        </Tabs.Panel>
        <Tabs.Panel id="errors">
          {trace.errors.length > 0 ? (
            <Card title="Errors in this request" description="Open one to see where it happened in the code"><EventLinks events={trace.errors} /></Card>
          ) : (
            <Nothing>No errors were saved for this request.</Nothing>
          )}
        </Tabs.Panel>
        <Tabs.Panel id="logs">
          <RequestLogs traceId={traceId} hideRequestLink empty={<Nothing>No logs were saved for this request. Projects save logs only after you turn it on in their settings.</Nothing>} />
        </Tabs.Panel>
      </Tabs>
    </>
  )
}

const PANEL = 'min-w-0 rounded-xl bg-primary shadow-xs ring-1 ring-secondary'

const Nothing = ({ children }: { children: string }) => <p className={cx(PANEL, 'px-5 py-10 text-center text-sm text-tertiary')}>{children}</p>

function Summary({ first, slowest }: { first: TimelineRow; slowest: TimelineRow }) {
  const total = first.step.durationMs
  if (slowest === first || total === 0) return null
  return (
    <p>
      Slowest part: <strong className="font-semibold text-primary">{describeStep(slowest.step).title}</strong> with {duration(slowest.ownMs)}
      {slowest.ownMs <= total && ` (${percent(share(slowest.ownMs, total))} of the time)`}
    </p>
  )
}
