import { useState } from 'react'
import { Button as AriaButton } from 'react-aria-components'
import { LevelBadge } from '@/components/app/IssueBadges'
import { Button } from '@/components/base/buttons/button'
import { navigate } from '@/hooks/use-route'
import { exactTime, fullTime } from '@/lib/format'
import type { Log } from '@/lib/types'
import { cx } from '@/utils/cx'

interface Props {
  logs: Log[]
  /** Set where the logs already belong to one open request. */
  hideRequestLink?: boolean
}

/** One line per log. Selecting a line shows the whole text and its details. */
export function LogList({ logs, hideRequestLink }: Props) {
  const [openId, setOpenId] = useState<string | null>(null)
  return (
    <ul className="px-2 pb-2">
      {logs.map((log) => {
        const open = log.id === openId
        return (
          <li key={log.id}>
            <AriaButton
              aria-expanded={open}
              onPress={() => setOpenId(open ? null : log.id)}
              className={cx(
                'flex w-full flex-wrap items-baseline gap-x-4 gap-y-1 rounded-lg px-3 py-1.5 text-left text-sm outline-focus-ring hover:bg-primary_hover focus-visible:outline-2 focus-visible:-outline-offset-2 md:flex-nowrap',
                open && 'bg-secondary',
              )}
            >
              <time dateTime={log.loggedAt} title={fullTime(log.loggedAt)} className="w-40 shrink-0 text-tertiary tabular-nums">{exactTime(log.loggedAt)}</time>
              <span className="w-20 shrink-0"><LevelBadge level={log.level} /></span>
              <span className="w-full min-w-0 truncate font-mono text-primary md:w-auto md:flex-1">{log.message}</span>
              <span className="max-w-40 shrink-0 truncate text-tertiary">{log.projectName}</span>
            </AriaButton>
            {open && <LogDetails log={log} hideRequestLink={hideRequestLink} />}
          </li>
        )
      })}
    </ul>
  )
}

function LogDetails({ log, hideRequestLink }: { log: Log; hideRequestLink?: boolean }) {
  const { traceId } = log
  const details = [
    ['Written by', log.logger],
    ['Environment', log.environment],
    ['App version', log.release],
    ...Object.entries(log.attributes),
  ].filter(([, value]) => value)
  return (
    <div className="mx-3 mb-3 flex flex-col gap-3 rounded-lg bg-secondary px-4 py-3 text-sm">
      <pre className="max-h-80 overflow-y-auto font-mono whitespace-pre-wrap text-primary [overflow-wrap:anywhere]">{log.message}</pre>
      <dl className="grid gap-x-6 gap-y-1 sm:grid-cols-[max-content_minmax(0,1fr)]">
        {details.map(([name, value]) => (
          <div key={name} className="contents">
            <dt className="text-tertiary">{name}</dt>
            <dd className="text-primary [overflow-wrap:anywhere]">{value}</dd>
          </div>
        ))}
      </dl>
      {traceId && !hideRequestLink && (
        <Button color="secondary" className="self-start" onPress={() => navigate({ view: 'trace', traceId })}>See the whole request</Button>
      )}
    </div>
  )
}
