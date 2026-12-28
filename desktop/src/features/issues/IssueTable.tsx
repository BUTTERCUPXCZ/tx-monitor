import { CheckCircle, RefreshCcw01 } from '@untitledui/icons'
import type { Selection } from 'react-aria-components'
import { LevelBadge, StatusBadge } from '@/components/app/IssueBadges'
import { TimeAgo } from '@/components/app/TimeAgo'
import { Table } from '@/components/application/table/table'
import { IconButton } from '@/components/base/buttons/icon-button'
import { navigate } from '@/hooks/use-route'
import { formatCount } from '@/lib/format'
import type { Issue, IssueStatus } from '@/lib/types'
import { readableTitle, sideOf, STATUS_WORDS } from '@/lib/words'

interface Props {
  issues: Issue[]
  showStatus: boolean
  selected: Selection
  onSelect: (selection: Selection) => void
  busy: boolean
  onSetStatus: (issue: Issue, status: IssueStatus) => void
}

export function IssueTable({ issues, showStatus, selected, onSelect, busy, onSetStatus }: Props) {
  return (
    <Table
      aria-label="Issues"
      selectionMode="multiple"
      selectionBehavior="toggle"
      selectedKeys={selected}
      onSelectionChange={onSelect}
      onRowAction={(key) => navigate({ view: 'issue', id: Number(key) })}
    >
      <Table.Header>
        <Table.Head isRowHeader label="What went wrong" className="w-full" />
        <Table.Head label="Project" />
        {showStatus && <Table.Head label="Status" />}
        <Table.Head label="Times" tooltip="How many times this error happened" />
        <Table.Head label="Last time" />
        <Table.Head aria-label="Action" />
      </Table.Header>
      <Table.Body items={issues} dependencies={[showStatus, busy]}>
        {(issue) => (
          <Table.Row id={issue.id} textValue={issue.title} className="cursor-pointer">
            <Table.Cell className="max-w-0">
              <IssueName issue={issue} />
            </Table.Cell>
            <Table.Cell>
              <span className="block whitespace-nowrap text-secondary">{issue.projectName}</span>
              <span className="block whitespace-nowrap">{sideOf(issue.platform)}</span>
            </Table.Cell>
            {showStatus && <Table.Cell><StatusBadge status={issue.status} /></Table.Cell>}
            <Table.Cell className="text-md font-semibold text-primary tabular-nums">{formatCount(issue.eventCount)}</Table.Cell>
            <Table.Cell><TimeAgo time={issue.lastSeen} /></Table.Cell>
            <Table.Cell className="pl-0"><QuickAction issue={issue} isDisabled={busy} onSetStatus={onSetStatus} /></Table.Cell>
          </Table.Row>
        )}
      </Table.Body>
    </Table>
  )
}

function QuickAction({ issue, isDisabled, onSetStatus }: { issue: Issue; isDisabled: boolean; onSetStatus: Props['onSetStatus'] }) {
  const next: IssueStatus = issue.status === 'OPEN' ? 'RESOLVED' : 'OPEN'
  return <IconButton icon={next === 'OPEN' ? RefreshCcw01 : CheckCircle} label={STATUS_WORDS[next].action} isDisabled={isDisabled} onPress={() => onSetStatus(issue, next)} />
}

function IssueName({ issue }: { issue: Issue }) {
  return (
    <div className="min-w-0">
      <span className="flex items-center gap-2">
        <span className="truncate text-md font-semibold text-primary">{readableTitle(issue.title, issue.exceptionType)}</span>
        {issue.level !== 'ERROR' && <LevelBadge level={issue.level} />}
      </span>
      {issue.location && <span className="mt-0.5 block truncate">in {issue.location.replace(/ in (?=[^ ]*$)/, ' › ')}</span>}
    </div>
  )
}
