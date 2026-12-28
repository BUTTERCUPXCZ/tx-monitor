import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { ChevronRight, XClose } from '@untitledui/icons'
import { Button as AriaButton } from 'react-aria-components'
import { Card } from '@/components/app/Card'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { Badge } from '@/components/base/badges/badges'
import { Button } from '@/components/base/buttons/button'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { fullTime } from '@/lib/format'
import { duration, momentText, type PerformanceFilters, RANGE_WORDS, requestQuery } from '@/lib/performance'
import type { TrafficKind, RequestSummary } from '@/lib/types'
import { cx } from '@/utils/cx'
import { reloadMs } from '@/lib/reload'

const MOST = 50

interface Props {
  projectId: number
  kind: TrafficKind
  things: string
  filters: PerformanceFilters
  onChange: (change: Partial<PerformanceFilters>) => void
}

/** The slowest requests of the selected moment and endpoint, or of the whole period. */
export function RequestList({ projectId, kind, things, filters, onChange }: Props) {
  const { range, endpoint, moment } = filters
  const failedOnly = filters.failedOnly && kind !== 'PAGE'
  const list = useQuery({
    queryKey: ['performance', 'requests', projectId, kind, range, endpoint, moment, failedOnly],
    queryFn: () => api.requests(requestQuery({ ...filters, failedOnly }, projectId, kind)),
    refetchInterval: reloadMs(filters.range),
    placeholderData: keepPreviousData,
  })
  return (
    <Card
      title={`Slowest ${things.toLowerCase()}`}
      description={`${moment ? momentText(moment, range) : `In the ${RANGE_WORDS[range]}`}. Open one to see which part was slow.`}
      actions={
        <div className="flex flex-wrap items-center gap-2">
          {moment && <Button color="secondary" iconTrailing={XClose} onPress={() => onChange({ moment: null })}>Selected time</Button>}
          {endpoint !== null && <Button color="secondary" iconTrailing={XClose} onPress={() => onChange({ endpoint: null })}><span className="block max-w-60 truncate">{endpoint}</span></Button>}
          {kind !== 'PAGE' && <Button color={failedOnly ? 'primary' : 'secondary'} aria-pressed={failedOnly} onPress={() => onChange({ failedOnly: !failedOnly })}>Only failed</Button>}
        </div>
      }
    >
      {list.isPending && <Loading>Loading requests…</Loading>}
      {list.isError && <div className="px-5 pb-5"><ErrorNote error={list.error} onRetry={() => void list.refetch()} /></div>}
      {list.data?.length === 0 && <p className="px-5 pb-6 text-sm text-tertiary">Nothing matches this selection.</p>}
      <ul className={cx('max-h-120 overflow-y-auto px-2 pb-2 @min-[90rem]:max-h-56', list.isPlaceholderData && 'opacity-60')}>
        {list.data?.map((request) => <li key={`${request.traceId}${request.startedAt}`}><RequestRow request={request} /></li>)}
      </ul>
      {list.data?.length === MOST && <p className="px-5 pb-4 text-sm text-tertiary">Only the {MOST} slowest are shown.</p>}
    </Card>
  )
}

const RequestRow = ({ request }: { request: RequestSummary }) => (
  <AriaButton
    onPress={() => navigate({ view: 'trace', traceId: request.traceId })}
    className="flex w-full items-center gap-4 rounded-lg px-3 py-2 text-left text-sm outline-focus-ring hover:bg-primary_hover focus-visible:outline-2 focus-visible:-outline-offset-2"
  >
    <span className="w-16 shrink-0 font-semibold text-primary tabular-nums">{duration(request.durationMs)}</span>
    <span className="min-w-0 flex-1">
      <span className="block truncate font-medium text-primary">{request.endpoint}</span>
      <span className="block truncate text-tertiary">{[fullTime(request.startedAt), request.environment].filter(Boolean).join(' · ')}</span>
    </span>
    {request.failed && <Badge color="error">{request.status ? `Failed (${request.status})` : 'Failed'}</Badge>}
    <ChevronRight aria-hidden className="size-5 shrink-0 text-fg-quaternary" />
  </AriaButton>
)
