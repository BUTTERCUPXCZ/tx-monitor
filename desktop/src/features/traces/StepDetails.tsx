import type { ReactNode } from 'react'
import { Tabs } from '@/components/application/tabs/tabs'
import { Badge } from '@/components/base/badges/badges'
import { duration } from '@/lib/performance'
import { describeStep, type TimelineRow } from '@/lib/trace'

interface Props {
  row: TimelineRow
  color: string | undefined
  startMs: number
}

/** Everything that is known about one step. */
export function StepDetails({ row: { step, ownMs }, color, startMs }: Props) {
  const tags = Object.entries(step.attributes)
  return (
    <div className="text-sm">
      <h3 className="flex items-center gap-2 border-b border-secondary px-4 py-3 text-sm text-primary">
        <span aria-hidden className="size-2 shrink-0 rounded-full" style={{ background: color }} />
        Step details
      </h3>
      <dl className="flex flex-col gap-4 p-4">
        <Detail name="Step ID"><span className="font-mono">{step.spanId}</span></Detail>
        <Detail name="App" dot={color}>{step.projectName}</Detail>
        <Detail name="What it is">{step.kind === 'SERVER' ? 'Request it received' : describeStep(step).title}</Detail>
      </dl>
      <Tabs defaultSelectedKey="times">
        <Tabs.List type="underline" aria-label="Details of the step" className="px-4">
          <Tabs.Item id="times">Times</Tabs.Item>
          <Tabs.Item id="tags" badge={tags.length}>Tags</Tabs.Item>
        </Tabs.List>
        <Tabs.Panel id="times">
          <dl className="flex flex-col gap-4 p-4">
            <Detail name="Result" color={step.failed ? 'error' : 'success'}>{step.failed ? `Failed${step.status ? ` with status ${step.status}` : ''}` : 'Worked'}</Detail>
            <Detail name="Took">{duration(step.durationMs)}</Detail>
            <Detail name="Without the steps inside">{duration(ownMs)}</Detail>
            <Detail name="Started after">{duration(Date.parse(step.startedAt) - startMs)}</Detail>
          </dl>
        </Tabs.Panel>
        <Tabs.Panel id="tags">
          <dl className="flex flex-col gap-4 p-4">
            <Detail name="name">{step.name}</Detail>
            {tags.map(([name, value]) => <Detail key={name} name={name}>{value}</Detail>)}
          </dl>
        </Tabs.Panel>
      </Tabs>
    </div>
  )
}

interface DetailProps {
  name: string
  color?: 'gray' | 'error' | 'success'
  dot?: string
  children: ReactNode
}

const Detail = ({ name, color, dot, children }: DetailProps) => (
  <div>
    <dt className="text-xs font-medium text-tertiary">{name}</dt>
    <dd className="mt-1.5"><Badge size="md" color={color} dot={dot} className="size-auto w-fit max-w-full whitespace-normal [overflow-wrap:anywhere]">{children}</Badge></dd>
  </div>
)
