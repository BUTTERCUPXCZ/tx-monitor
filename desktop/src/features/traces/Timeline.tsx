import { ChevronDown, ChevronRight, Clock } from '@untitledui/icons'
import { useState } from 'react'
import { Button as AriaButton } from 'react-aria-components'
import { Badge } from '@/components/base/badges/badges'
import { Button } from '@/components/base/buttons/button'
import { duration } from '@/lib/performance'
import { describeStep, type TimelineRow, treeLines, visibleRows } from '@/lib/trace'
import { cx } from '@/utils/cx'
import { StepBar, TimeAxis } from './StepBar'
import { StepDetails } from './StepDetails'
import { StepIcon } from './StepIcon'
import { TreeLines } from './TreeLines'

const COLUMNS = 'grid gap-x-6 px-5 md:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]'

interface Props {
  rows: TimelineRow[]
  slowest: TimelineRow
  selected: TimelineRow
  colors: Map<number, string>
  totalMs: number
  onSelect: (row: TimelineRow) => void
}

/** All steps in the order they contain each other. Steps with others inside can be folded. */
export function Timeline({ rows, slowest, selected, colors, totalMs, onSelect }: Props) {
  const [folded, setFolded] = useState<ReadonlySet<string>>(new Set())
  const toggle = (id: string) => {
    const next = new Set(folded)
    if (!next.delete(id)) next.add(id)
    setFolded(next)
  }
  const parents = rows.filter(({ inside }) => inside > 0).map(({ step }) => step.spanId)
  const visible = visibleRows(rows, folded)
  const lines = treeLines(visible)
  const startMs = Math.min(...rows.map(({ step }) => Date.parse(step.startedAt)))
  return (
    <div className="pb-3">
      <div className={cx(COLUMNS, 'items-center border-b border-secondary py-2')}>
        <Button size="xs" color="secondary" className="w-max" isDisabled={parents.length === 0} onPress={() => setFolded(new Set(folded.size > 0 ? [] : parents))}>
          {folded.size > 0 ? 'Show all steps' : 'Fold all steps'}
        </Button>
        <span aria-hidden className="hidden md:block"><TimeAxis totalMs={totalMs} /></span>
      </div>
      <ol>
        {visible.map((row, index) => (
          <li key={row.step.spanId}>
            <Step
              row={row}
              lines={lines[index] ?? []}
              color={colors.get(row.step.projectId)}
              startMs={startMs}
              selected={row === selected}
              isSlowest={row === slowest && rows.length > 1}
              folded={folded.has(row.step.spanId)}
              onSelect={() => onSelect(row)}
              onFold={() => toggle(row.step.spanId)}
            />
            {row === selected && (
              <div className="border-y border-secondary lg:hidden"><StepDetails row={row} color={colors.get(row.step.projectId)} startMs={startMs} /></div>
            )}
          </li>
        ))}
      </ol>
    </div>
  )
}

interface StepProps {
  row: TimelineRow
  lines: boolean[]
  color: string | undefined
  startMs: number
  selected: boolean
  isSlowest: boolean
  folded: boolean
  onSelect: () => void
  onFold: () => void
}

function Step({ row, lines, color, startMs, selected, isSlowest, folded, onSelect, onFold }: StepProps) {
  const { step, inside } = row
  const { title, text } = describeStep(step)
  // An address says more than "Request to another app"; for an AI model it is the other way round.
  const [name, meaning] = step.kind === 'AI' ? [title, text] : [text, title]
  const after = `${duration(Date.parse(step.startedAt) - startMs)} after start`
  return (
    <div className={cx(COLUMNS, 'relative text-sm hover:bg-primary_hover', selected && 'bg-secondary')}>
      <div className="flex min-w-0">
        <TreeLines lines={lines} hasInside={inside > 0 && !folded} />
        <div className="min-w-0 flex-1 py-2.5">
          <div className="flex items-center gap-2">
            {inside > 0 ? (
              <Button
                size="xs"
                color="secondary"
                iconLeading={folded ? ChevronRight : ChevronDown}
                aria-expanded={!folded}
                aria-label={`${folded ? 'Show' : 'Hide'} the ${inside} inside ${name}`}
                onPress={onFold}
                className="z-10 h-6 shrink-0 gap-0 px-1! py-0! text-xs tabular-nums"
              >
                {inside}
              </Button>
            ) : (
              <StepIcon step={step} />
            )}
            {/* The button covers the whole row, so the bar can be selected too. */}
            <AriaButton
              aria-pressed={selected}
              onPress={onSelect}
              className="min-w-0 truncate text-left font-mono font-medium text-primary outline-hidden after:absolute after:inset-0 after:outline-focus-ring focus-visible:after:outline-2 focus-visible:after:-outline-offset-2"
            >
              {name}
            </AriaButton>
            {isSlowest && <Badge color="warning">Slowest</Badge>}
            {step.failed && <Badge color="error">Failed</Badge>}
          </div>
          <p className="mt-1.5 ml-6 flex min-w-0 items-center gap-2 text-tertiary">
            <span aria-hidden className="h-3.5 w-0.75 shrink-0 rounded-sm" style={{ background: color }} />
            <span className="truncate">{[...new Set([step.projectName, meaning, after])].join(' · ')}</span>
          </p>
        </div>
      </div>
      <div className="pb-2.5 md:pt-4">
        <span aria-hidden className="relative block h-2.5"><StepBar row={row} color={color} className="inset-y-0" /></span>
        <Took row={row} />
      </div>
    </div>
  )
}

/** The time stands under the start of its bar. Near the end it is placed before the edge instead. */
const Took = ({ row: { step, left } }: { row: TimelineRow }) => (
  <span className="mt-1.5 flex w-max items-center gap-1 text-primary tabular-nums" style={{ marginLeft: `min(${left}%, 100% - 5rem)` }}>
    <Clock aria-hidden className="size-3.5 text-fg-quaternary" />
    {duration(step.durationMs)}
  </span>
)
