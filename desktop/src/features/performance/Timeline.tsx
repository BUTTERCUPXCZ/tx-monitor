import { useState } from 'react'
import { Button as AriaButton } from 'react-aria-components'
import { Badge } from '@/components/base/badges/badges'
import { duration } from '@/lib/performance'
import { describeStep, type TimelineRow } from '@/lib/trace'
import { cx } from '@/utils/cx'

const DEEPEST_INDENT = 6

export function Timeline({ rows, slowest }: { rows: TimelineRow[]; slowest: TimelineRow }) {
  const [openId, setOpenId] = useState<string | null>(null)
  return (
    <ol className="px-2 pb-3">
      {rows.map((row) => {
        const { spanId } = row.step
        const open = spanId === openId
        return (
          <li key={spanId}>
            <StepButton row={row} open={open} isSlowest={row === slowest && rows.length > 1} onPress={() => setOpenId(open ? null : spanId)} />
            {open && <StepDetails row={row} />}
          </li>
        )
      })}
    </ol>
  )
}

interface StepButtonProps {
  row: TimelineRow
  open: boolean
  isSlowest: boolean
  onPress: () => void
}

function StepButton({ row, open, isSlowest, onPress }: StepButtonProps) {
  const { step, depth, left, width } = row
  const { title, text } = describeStep(step)
  return (
    <AriaButton
      aria-expanded={open}
      onPress={onPress}
      className={cx(
        'grid w-full items-center gap-x-4 gap-y-1 rounded-lg px-3 py-2 text-left text-sm outline-focus-ring hover:bg-primary_hover focus-visible:outline-2 focus-visible:-outline-offset-2 md:grid-cols-[minmax(0,2fr)_minmax(0,3fr)_4.5rem]',
        open && 'bg-secondary',
      )}
    >
      <span className="min-w-0" style={{ paddingLeft: `${Math.min(depth, DEEPEST_INDENT)}rem` }}>
        <span className="flex items-center gap-2">
          <span className="truncate font-medium text-primary">{title}</span>
          {isSlowest && <Badge color="warning">Slowest</Badge>}
          {step.failed && <Badge color="error">Failed</Badge>}
        </span>
        <span className="block truncate text-tertiary">{text}</span>
      </span>
      <span aria-hidden className="relative block h-2.5">
        <span
          className="absolute inset-y-0 rounded-sm"
          style={{ left: `min(${left}%, 100% - 3px)`, width: `max(3px, ${width}%)`, background: step.failed ? 'var(--chart-failed)' : 'var(--chart-main)' }}
        />
      </span>
      <span className="font-semibold text-primary tabular-nums md:text-right">{duration(step.durationMs)}</span>
    </AriaButton>
  )
}

function StepDetails({ row: { step, ownMs } }: { row: TimelineRow }) {
  const details = [
    ['App', step.projectName],
    ['Time by itself', duration(ownMs)],
    ['Name', step.name],
    ...Object.entries(step.attributes),
  ]
  return (
    <dl className="mx-3 mb-3 grid gap-x-6 gap-y-1 rounded-lg bg-secondary px-4 py-3 text-sm sm:grid-cols-[max-content_minmax(0,1fr)]">
      {details.map(([name, value]) => (
        <div key={name} className="contents">
          <dt className="text-tertiary">{name}</dt>
          <dd className="text-primary [overflow-wrap:anywhere]">{value}</dd>
        </div>
      ))}
    </dl>
  )
}
