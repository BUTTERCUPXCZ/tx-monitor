import { useQuery } from '@tanstack/react-query'
import { Bell01, CheckCircle } from '@untitledui/icons'
import { useState } from 'react'
import { Dialog, DialogTrigger, Heading, Popover } from 'react-aria-components'
import { HealthMark } from '@/components/app/HealthMark'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { TimeAgo } from '@/components/app/TimeAgo'
import { Button } from '@/components/base/buttons/button'
import { IconButton } from '@/components/base/buttons/icon-button'
import { useAttention } from '@/hooks/use-attention'
import { navigate } from '@/hooks/use-route'
import { useSetStatus } from '@/hooks/use-set-status'
import { isSignedOut } from '@/lib/account'
import { api } from '@/lib/api'
import { type Concern, headline } from '@/lib/attention'
import { formatCount } from '@/lib/format'
import { getConnection } from '@/lib/native'
import type { Route } from '@/lib/route'
import type { Issue } from '@/lib/types'
import { cx } from '@/utils/cx'
import { IssueItem } from './IssueItem'

const MOST_ISSUES = 10

/** Only for people who are signed in. The app asks for the account; this only reads the answer. */
export function NotificationBell() {
  const connection = useQuery({ queryKey: ['connection'], queryFn: getConnection, enabled: false })
  const account = useQuery({ queryKey: ['account'], queryFn: api.account, enabled: false })
  const signedIn = connection.data?.hasToken === true && account.data?.needsAdmin === false && !isSignedOut(account.error)
  return signedIn ? <Bell /> : null
}

function Bell() {
  const attention = useAttention()
  const { count } = attention
  return (
    <DialogTrigger>
      <span className="relative">
        <IconButton icon={Bell01} label={count > 0 ? `Notifications, ${formatCount(count)} open` : 'Notifications'} />
        {count > 0 && (
          <span aria-hidden className="pointer-events-none absolute -top-1 left-5.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-error-solid px-1 text-[0.6875rem] font-semibold text-white tabular-nums ring-2 ring-canvas">
            {count > 99 ? '99+' : count}
          </span>
        )}
      </span>
      <Popover
        placement="bottom right"
        className={({ isEntering, isExiting }) =>
          cx(
            'w-105 max-w-[calc(100vw-1.5rem)] origin-(--trigger-anchor-point) overflow-hidden rounded-xl bg-primary shadow-lg ring-1 ring-secondary_alt',
            isEntering && 'animate-in duration-150 ease-out fade-in zoom-in-95',
            isExiting && 'animate-out duration-100 ease-out fade-out',
          )
        }
      >
        <Dialog className="flex max-h-[min(40rem,calc(100vh-5rem))] flex-col outline-hidden">
          {({ close }) => <Panel {...attention} close={close} />}
        </Dialog>
      </Popover>
    </DialogTrigger>
  )
}

function Panel({ concerns, issues, totalIssues, count, checking, error, retry, close }: ReturnType<typeof useAttention> & { close: () => void }) {
  const [fixed, setFixed] = useState<Issue | null>(null)
  const setStatus = useSetStatus()
  const open = (route: Route) => {
    navigate(route)
    close()
  }
  return (
    <>
      <div className="border-b border-secondary px-5 py-4">
        <Heading slot="title" className="text-md text-primary">Notifications</Heading>
        <p className="mt-0.5 text-sm text-tertiary">{error ? 'Could not check everything' : checking ? 'Checking your apps…' : headline(count)}</p>
      </div>
      <div className="min-h-0 flex-1 overflow-y-auto">
        {(error ?? setStatus.error) && <div className="p-3"><ErrorNote error={(error ?? setStatus.error)!} onRetry={error ? retry : undefined} /></div>}
        {checking && !error && count === 0 && <Loading>Checking your apps…</Loading>}
        {!checking && !error && count === 0 && <EmptyNote icon={CheckCircle} title="All clear">New errors and alerts appear here by themselves.</EmptyNote>}
        <ul className="divide-y divide-secondary">
          {concerns.map((concern) => <li key={concern.key}><ConcernItem concern={concern} onOpen={open} /></li>)}
          {issues.slice(0, MOST_ISSUES).map((issue) => (
            <li key={issue.id}>
              <IssueItem
                issue={issue}
                busy={setStatus.isPending}
                onOpen={open}
                onFix={() => setStatus.mutate({ ids: [issue.id], status: 'RESOLVED' }, { onSuccess: () => setFixed(issue) })}
              />
            </li>
          ))}
        </ul>
      </div>
      {(fixed || totalIssues > 0) && (
        <div className="flex min-h-12 items-center justify-between gap-3 border-t border-secondary px-5 py-2 text-sm text-tertiary">
          <p role="status" className="flex items-center gap-2">
            {fixed && (
              <>
                Marked as fixed
                <Button color="link-color" isDisabled={setStatus.isPending} onPress={() => setStatus.mutate({ ids: [fixed.id], status: 'OPEN' }, { onSuccess: () => setFixed(null) })}>Undo</Button>
              </>
            )}
          </p>
          <Button color="link-gray" onPress={() => open({ view: 'issues' })}>{totalIssues > MOST_ISSUES ? `See all ${formatCount(totalIssues)} issues` : 'Go to issues'}</Button>
        </div>
      )}
    </>
  )
}

const ConcernItem = ({ concern, onOpen }: { concern: Concern; onOpen: (route: Route) => void }) => (
  <button type="button" onClick={() => onOpen(concern.target)} className="block w-full px-5 py-3.5 text-left outline-focus-ring hover:bg-primary_hover focus-visible:outline-2 focus-visible:-outline-offset-2">
    <span className="flex items-center gap-2 text-sm text-tertiary">
      <HealthMark health={concern.health} />
      <span className="min-w-0 flex-1 truncate">{concern.app}</span>
      {concern.since && <span className="shrink-0"><TimeAgo time={concern.since} /></span>}
    </span>
    <span className="mt-1 block text-sm font-medium text-primary [overflow-wrap:anywhere]">{concern.title}</span>
    <span className="mt-0.5 block text-sm text-tertiary [overflow-wrap:anywhere]">{concern.detail}</span>
  </button>
)
