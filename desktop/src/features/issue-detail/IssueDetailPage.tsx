import { useQuery } from '@tanstack/react-query'
import { ArrowLeft } from '@untitledui/icons'
import type { ReactNode } from 'react'
import { LevelBadge, StatusBadge } from '@/components/app/IssueBadges'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { TimeAgo } from '@/components/app/TimeAgo'
import { Button } from '@/components/base/buttons/button'
import { StatusActions } from '@/features/issues/StatusActions'
import { navigate } from '@/hooks/use-route'
import { useSetStatus } from '@/hooks/use-set-status'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import type { Issue, IssueStatus } from '@/lib/types'
import { readableTitle, sideOf } from '@/lib/words'
import { EventsSection } from './EventsSection'

const NEXT_STEP: Record<IssueStatus, string> = {
  OPEN: 'Fix the code shown below, then mark this as fixed. If the error returns, it opens again by itself.',
  RESOLVED: 'You marked this as fixed. If the error returns, it opens again by itself.',
  IGNORED: 'You ignored this. New errors are still counted, but you get no notifications.',
}

const BackLink = () => (
  <Button color="link-gray" iconLeading={ArrowLeft} onPress={() => navigate({ view: 'issues' })} className="self-start">Back to issues</Button>
)

export function IssueDetailPage({ id }: { id: number }) {
  const issue = useQuery({ queryKey: ['issue', id], queryFn: () => api.issue(id) })
  const setStatus = useSetStatus()

  if (issue.isPending) return <Loading>Loading the issue…</Loading>
  if (issue.isError) {
    return (
      <>
        <BackLink />
        <ErrorNote error={issue.error} onRetry={() => void issue.refetch()} />
      </>
    )
  }
  const { data } = issue
  return (
    <>
      <PageHeader
        before={<BackLink />}
        title={readableTitle(data.title, data.exceptionType)}
        description={NEXT_STEP[data.status]}
        actions={<StatusActions current={data.status} isDisabled={setStatus.isPending} onChange={(status) => setStatus.mutate({ ids: [id], status })} />}
      />
      {setStatus.error && <ErrorNote error={setStatus.error} />}
      <Facts issue={data} />
      <EventsSection issueId={id} />
    </>
  )
}

function Facts({ issue }: { issue: Issue }) {
  return (
    <dl className="flex flex-wrap items-start gap-x-10 gap-y-4 rounded-xl bg-primary px-5 py-4 text-sm shadow-xs ring-1 ring-secondary">
      <Fact name="Status"><StatusBadge status={issue.status} /></Fact>
      {issue.level !== 'ERROR' && <Fact name="How serious"><LevelBadge level={issue.level} /></Fact>}
      <Fact name="App">{issue.projectName} ({sideOf(issue.platform)})</Fact>
      <Fact name="Happened">{issue.eventCount === 1 ? 'Once' : `${formatCount(issue.eventCount)} times`}</Fact>
      <Fact name="First time"><TimeAgo time={issue.firstSeen} /></Fact>
      <Fact name="Last time"><TimeAgo time={issue.lastSeen} /></Fact>
      {issue.exceptionType && <Fact name="Error type"><span className="[overflow-wrap:anywhere]">{issue.exceptionType}</span></Fact>}
    </dl>
  )
}

const Fact = ({ name, children }: { name: string; children: ReactNode }) => (
  <div>
    <dt className="text-tertiary">{name}</dt>
    <dd className="mt-1 font-medium text-primary">{children}</dd>
  </div>
)
