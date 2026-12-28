import { useQuery } from '@tanstack/react-query'
import { Card } from '@/components/app/Card'
import { api } from '@/lib/api'
import { LOGS_PER_LOAD } from '@/lib/log-query'
import { LogList } from './LogList'

/** What the apps logged during one request. Shows nothing without logs, because they are optional. */
export function RequestLogs({ traceId, hideRequestLink }: { traceId: string; hideRequestLink?: boolean }) {
  const logs = useQuery({ queryKey: ['logs', 'request', traceId], queryFn: () => api.requestLogs(traceId) })
  if (!logs.data?.length) return null
  return (
    <Card
      title="Logs of this request"
      description={logs.data.length === LOGS_PER_LOAD ? `The last ${LOGS_PER_LOAD} lines, oldest first` : 'What the apps wrote while it ran, oldest first'}
    >
      <LogList logs={logs.data} hideRequestLink={hideRequestLink} />
    </Card>
  )
}
