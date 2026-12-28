import { AlertCircle, Calendar, Clock, Dataflow03, LayersThree01 } from '@untitledui/icons'
import type { FC, ReactNode } from 'react'
import { CopyButton } from '@/components/app/CopyButton'
import { Badge } from '@/components/base/badges/badges'
import { formatCount, fullTime } from '@/lib/format'
import { duration } from '@/lib/performance'
import type { TimelineRow } from '@/lib/trace'
import type { TraceStep } from '@/lib/types'
import { TraceOverview } from './StepBar'

interface Props {
  traceId: string
  rows: TimelineRow[]
  colors: Map<number, string>
  totalMs: number
}

/** The facts of a request, and all its steps at a glance. */
export function TraceHeader({ traceId, rows, colors, totalMs }: Props) {
  const steps = rows.map(({ step }) => step)
  const failed = steps.filter((step) => step.failed).length
  return (
    <section aria-label="Overview" className="rounded-xl bg-primary shadow-xs ring-1 ring-secondary">
      <div className="flex flex-wrap items-start justify-between gap-x-8 gap-y-4 px-5 py-4">
        <div className="flex min-w-0 flex-col gap-3">
          <div className="flex flex-wrap items-center gap-2 text-sm">
            <Badge size="md" icon={Dataflow03}>Trace ID</Badge>
            <span className="font-mono text-secondary [overflow-wrap:anywhere]">{traceId}</span>
            <CopyButton text={traceId} label="Copy the trace ID" />
          </div>
          <div className="flex flex-wrap items-center gap-x-5 gap-y-2 text-sm text-secondary">
            <Fact icon={LayersThree01}>{colors.size === 1 ? '1 app' : `Across ${colors.size} apps`}</Fact>
            <Fact icon={Clock}>{duration(totalMs)}</Fact>
            {steps[0] && <Fact icon={Calendar}>{fullTime(steps[0].startedAt)}</Fact>}
            {appNames(steps, colors).map(({ name, color }) => <Badge key={color + name} dot={color}>{name}</Badge>)}
          </div>
        </div>
        <dl className="flex gap-8">
          <Count icon={Dataflow03} name="Steps">{formatCount(steps.length)}</Count>
          <Count icon={AlertCircle} name="Failed">{formatCount(failed)}</Count>
        </dl>
      </div>
      <TraceOverview rows={rows} colors={colors} totalMs={totalMs} />
    </section>
  )
}

const appNames = (steps: TraceStep[], colors: Map<number, string>) =>
  [...colors].map(([id, color]) => ({ name: steps.find((step) => step.projectId === id)?.projectName ?? '', color }))

interface FactProps {
  icon: FC<{ className?: string; 'aria-hidden'?: 'true' }>
  children: ReactNode
}

const Fact = ({ icon: Icon, children }: FactProps) => (
  <span className="flex items-center gap-1.5 tabular-nums"><Icon aria-hidden="true" className="size-4 text-fg-quaternary" />{children}</span>
)

const Count = ({ icon: Icon, name, children }: FactProps & { name: string }) => (
  <div className="flex flex-col items-end">
    <dt className="flex items-center gap-1.5 text-sm text-tertiary"><Icon aria-hidden="true" className="size-4 text-fg-quaternary" />{name}</dt>
    <dd className="mt-1 text-display-xs font-semibold text-primary tabular-nums">{children}</dd>
  </div>
)
