import { CheckCircle, Clock } from '@untitledui/icons'
import { Card } from '@/components/app/Card'
import { TimeAgo } from '@/components/app/TimeAgo'
import { Badge, type BadgeColor } from '@/components/base/badges/badges'
import { useNow } from '@/hooks/use-now'
import { type ConnectionState, connectionOf, signalsOf, STATE_WORDS } from '@/lib/connection'
import { exactTime, timeAgo } from '@/lib/format'
import type { Project } from '@/lib/types'

const COLORS: Record<ConnectionState, BadgeColor> = { waiting: 'gray', connected: 'success', silent: 'warning', quiet: 'gray' }

/** Whether data of this app arrives, and which kinds. */
export function ConnectionCard({ project }: { project: Project }) {
  const now = useNow(1_000)
  const { state, lastAt } = connectionOf(project, now)
  const at = lastAt === null ? '' : new Date(lastAt).toISOString()
  const seconds = lastAt === null ? 0 : Math.round((now - lastAt) / 1_000)
  const words: Record<ConnectionState, string> = {
    waiting: 'Nothing has arrived yet. This changes by itself a few seconds after your app starts.',
    connected: `Last data ${seconds >= 5 && seconds < 60 ? `${seconds} seconds ago` : timeAgo(at, now)}.`,
    silent: `No data since ${at && exactTime(at)}. The app has stopped, or was started without the settings for TX Monitor.`,
    quiet: `Last data ${at && exactTime(at)}. More arrives when somebody uses the app.`,
  }
  return (
    <Card title="Connection" description={words[state]} actions={<Badge color={COLORS[state]} size="md" dot="currentColor"><span role="status">{STATE_WORDS[state]}</span></Badge>}>
      <ul className="grid gap-3 px-5 pb-5 @lg:grid-cols-2 @4xl:grid-cols-4">
        {signalsOf(project.platform).map(({ signal, name }) => {
          const arrival = project.arrivals.find((candidate) => candidate.signal === signal)
          const Icon = arrival ? CheckCircle : Clock
          return (
            <li key={signal} className="flex items-start gap-2 text-sm">
              <Icon aria-hidden className={arrival ? 'mt-0.5 size-4 shrink-0 text-fg-success-primary' : 'mt-0.5 size-4 shrink-0 text-fg-quaternary'} />
              <div>
                <p className="font-medium text-secondary">{name}</p>
                <p className="text-tertiary">
                  {arrival ? <TimeAgo time={arrival.lastAt} /> : signal === 'ERRORS' ? 'None so far' : 'Nothing yet'}
                  {arrival && signal === 'LOGS' && !project.storeLogs && ', not saved'}
                </p>
              </div>
            </li>
          )
        })}
      </ul>
    </Card>
  )
}
