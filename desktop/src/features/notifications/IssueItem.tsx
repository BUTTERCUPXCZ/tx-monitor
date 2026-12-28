import { useQuery } from '@tanstack/react-query'
import { AlertTriangle } from '@untitledui/icons'
import { useId, useState } from 'react'
import { ErrorNote } from '@/components/app/Notice'
import { TimeAgo } from '@/components/app/TimeAgo'
import { Button } from '@/components/base/buttons/button'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import type { Route } from '@/lib/route'
import type { Issue } from '@/lib/types'
import { describePlace, readableTitle, readSteps } from '@/lib/words'

const LAST_STEPS = 4

interface Props {
  issue: Issue
  busy: boolean
  onOpen: (route: Route) => void
  onFix: () => void
}

/** One open error. Its cause unfolds in place, so a quick look does not leave the page. */
export function IssueItem({ issue, busy, onOpen, onFix }: Props) {
  const [open, setOpen] = useState(false)
  const id = useId()
  return (
    <article aria-labelledby={id} className="px-5 py-3.5">
      <p className="flex items-center gap-2 text-sm text-tertiary">
        <AlertTriangle aria-hidden className="size-4 shrink-0 text-fg-warning-primary" />
        <span className="min-w-0 flex-1 truncate">{issue.projectName}</span>
        <span className="shrink-0"><TimeAgo time={issue.lastSeen} /></span>
      </p>
      <h3 id={id} className="mt-1 line-clamp-2 font-sans text-sm font-medium text-primary [overflow-wrap:anywhere]">{readableTitle(issue.title, issue.exceptionType)}</h3>
      <div className="mt-1.5 flex items-center gap-4 text-sm text-tertiary">
        <span className="flex-1">{issue.eventCount === 1 ? 'Once' : `${formatCount(issue.eventCount)} times`}</span>
        <Button color="link-gray" aria-expanded={open} onPress={() => setOpen(!open)}>{open ? 'Hide the cause' : 'See the cause'}</Button>
        <Button color="link-color" isDisabled={busy} onPress={onFix}>Mark as fixed</Button>
      </div>
      {open && <Cause issue={issue} onOpen={onOpen} />}
    </article>
  )
}

/** The newest time it happened: the message, the place in our own code, and what the user did. */
function Cause({ issue, onOpen }: Pick<Props, 'issue' | 'onOpen'>) {
  const cause = useQuery({
    queryKey: ['events', issue.id, 'newest'],
    queryFn: async () => {
      const [newest] = await api.events(issue.id)
      return newest ? api.event(newest.id) : null
    },
  })
  const error = cause.data?.error
  const place = cause.data?.frames.find(({ inApp }) => inApp)
  const steps = readSteps(error?.attributes ?? {}).slice(-LAST_STEPS)
  return (
    <div className="mt-3 flex animate-in flex-col gap-3 rounded-lg bg-secondary p-3.5 text-sm duration-200 ease-out fade-in slide-in-from-top-1">
      {cause.isPending && <p role="status" className="text-tertiary">Loading the cause…</p>}
      {cause.isError && <ErrorNote error={cause.error} onRetry={() => void cause.refetch()} />}
      {cause.data === null && <p className="text-tertiary">The details of this error are no longer saved.</p>}
      {error && (
        <div className="flex flex-col gap-3">
          <div className="min-w-0">
            <p className="line-clamp-4 font-mono text-primary [overflow-wrap:anywhere]">{readableTitle(error.message ?? issue.title, error.exceptionType)}</p>
            {(place || issue.location) && <p className="mt-1.5 text-tertiary [overflow-wrap:anywhere]">{place ? describePlace(place) : issue.location}</p>}
          </div>
          {steps.length > 0 && (
            <div className="min-w-0">
              <p className="font-medium text-secondary">Just before it</p>
              <ol className="mt-1.5 flex flex-col gap-1 text-tertiary">
                {steps.map((step, index) => <li key={index} className="[overflow-wrap:anywhere]">{step.action} {step.text}</li>)}
              </ol>
            </div>
          )}
        </div>
      )}
      <Button color="link-color" className="self-start" onPress={() => onOpen({ view: 'issue', id: issue.id })}>Open the issue</Button>
    </div>
  )
}
