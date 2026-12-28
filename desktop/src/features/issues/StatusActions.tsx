import { CheckCircle, RefreshCcw01, SlashCircle01 } from '@untitledui/icons'
import { Button } from '@/components/base/buttons/button'
import { Tooltip } from '@/components/base/tooltip/tooltip'
import type { IssueStatus } from '@/lib/types'
import { STATUS_WORDS } from '@/lib/words'

const ORDER: { status: IssueStatus; icon: typeof CheckCircle }[] = [
  { status: 'RESOLVED', icon: CheckCircle },
  { status: 'IGNORED', icon: SlashCircle01 },
  { status: 'OPEN', icon: RefreshCcw01 },
]

interface Props {
  /** The current status; "ALL" when the issues differ. */
  current: IssueStatus | 'ALL'
  isDisabled: boolean
  onChange: (status: IssueStatus) => void
}

export const StatusActions = ({ current, isDisabled, onChange }: Props) =>
  ORDER.filter(({ status }) => status !== current).map(({ status, icon }) => (
    <Tooltip key={status} title={STATUS_WORDS[status].help}>
      <Button color={status === 'RESOLVED' ? 'primary' : 'secondary'} iconLeading={icon} isDisabled={isDisabled} onPress={() => onChange(status)}>
        {STATUS_WORDS[status].action}
      </Button>
    </Tooltip>
  ))
