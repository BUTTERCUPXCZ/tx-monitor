import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Card } from '@/components/app/Card'
import { api } from '@/lib/api'
import { LOGS_PER_LOAD } from '@/lib/log-query'
import { LogList } from './LogList'

interface Props {
  traceId: string
  hideRequestLink?: boolean
  /** Shown without logs. Logs are optional, so by default nothing is. */
  empty?: ReactNode
}

/** What the apps logged during one request. */
export function RequestLogs({ traceId, hideRequestLink, empty = null }: Props) {
  const logs = useQuery({ queryKey: ['logs', 'request', traceId], queryFn: () => api.requestLogs(traceId) })
  if (!logs.data?.length) return logs.isPending ? null : empty
  return (
    <Card
      title="Logs of this request"
      description={logs.data.length === LOGS_PER_LOAD ? `The last ${LOGS_PER_LOAD} lines, oldest first` : 'What the apps wrote while it ran, oldest first'}
    >
      <LogList logs={logs.data} hideRequestLink={hideRequestLink} />
    </Card>
  )
}
