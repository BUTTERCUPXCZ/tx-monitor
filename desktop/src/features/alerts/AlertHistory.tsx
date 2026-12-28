import { Badge } from '@/components/base/badges/badges'
import { ALERT_WORDS } from '@/lib/alerts'
import { fullTime } from '@/lib/format'
import { duration } from '@/lib/performance'
import type { Alert } from '@/lib/types'

export function AlertHistory({ alerts }: { alerts: Alert[] }) {
  if (alerts.length === 0) {
    return <p className="border-t border-secondary px-5 py-6 text-sm text-tertiary">Nothing yet. Alerts appear here when an app passes its limit.</p>
  }
  return (
    <ul className="border-t border-secondary px-5">
      {alerts.map((alert) => {
        const { problem, format } = ALERT_WORDS[alert.kind]
        return (
          <li key={alert.id} className="flex flex-wrap items-center gap-x-4 gap-y-1 border-b border-secondary py-3 last:border-b-0">
            <div className="min-w-0 flex-1 basis-60">
              <p className="text-sm font-medium text-primary [overflow-wrap:anywhere]">
                {alert.projectName} {alert.endedAt ? problem.replace(/^is/, 'was').replace(/^fails/, 'failed') : problem}
              </p>
              <p className="text-sm text-tertiary">Up to {format(alert.worst)}, the limit was {format(alert.threshold)}</p>
            </div>
            <time dateTime={alert.startedAt} className="text-sm text-tertiary">{fullTime(alert.startedAt)}</time>
            <Badge color={alert.endedAt ? 'gray' : 'error'}>
              {alert.endedAt ? `Lasted ${duration(Date.parse(alert.endedAt) - Date.parse(alert.startedAt))}` : 'Now'}
            </Badge>
          </li>
        )
      })}
    </ul>
  )
}
