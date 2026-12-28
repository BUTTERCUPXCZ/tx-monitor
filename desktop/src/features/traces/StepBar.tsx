import { duration } from '@/lib/performance'
import type { TimelineRow } from '@/lib/trace'
import { cx } from '@/utils/cx'

const LEVELS = 8
const LEVEL_PX = 10
const PARTS = [0, 1, 2, 3, 4]

interface BarProps {
  row: TimelineRow
  color: string | undefined
  className?: string
  top?: number
}

/** When a step ran and how long. Failed steps are red, and also named as failed in the list. */
export const StepBar = ({ row: { step, left, width }, color, className, top }: BarProps) => (
  <span
    className={cx('absolute rounded-sm', className)}
    style={{ top, left: `min(${left}%, 100% - 3px)`, width: `max(3px, ${width}%)`, background: step.failed ? 'var(--chart-failed)' : color }}
  />
)

export const TimeAxis = ({ totalMs }: { totalMs: number }) => (
  <span className="flex justify-between text-xs text-tertiary tabular-nums">
    {PARTS.map((part) => <span key={part}>{duration((totalMs * part) / (PARTS.length - 1))}</span>)}
  </span>
)

interface OverviewProps {
  rows: TimelineRow[]
  colors: Map<number, string>
  totalMs: number
}

/** The whole request at a glance: steps below others are inside them. */
export function TraceOverview({ rows, colors, totalMs }: OverviewProps) {
  const levels = Math.min(LEVELS, Math.max(...rows.map(({ depth }) => depth)) + 1)
  return (
    <div className="flex flex-col gap-2 px-5 pb-4">
      <div role="img" aria-label="Overview of all steps. The list below has the same steps." className="relative" style={{ height: levels * LEVEL_PX }}>
        {rows.filter(({ depth }) => depth < LEVELS).map((row) => (
          <StepBar key={row.step.spanId} row={row} color={colors.get(row.step.projectId)} top={row.depth * LEVEL_PX} className="h-2 ring-1 ring-bg-primary" />
        ))}
      </div>
      <TimeAxis totalMs={totalMs} />
    </div>
  )
}
