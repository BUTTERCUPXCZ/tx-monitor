import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { ChevronDown } from '@untitledui/icons'
import { type ReactNode, useId } from 'react'
import { HealthMark } from '@/components/app/HealthMark'
import { Spark } from '@/components/app/Spark'
import { api } from '@/lib/api'
import type { Health } from '@/lib/attention'
import { PLATFORM_NAMES } from '@/lib/format'
import { readyMadeCharts } from '@/lib/metrics'
import { duration, type Range } from '@/lib/performance'
import { RELOAD_MS } from '@/lib/reload'
import type { Project } from '@/lib/types'
import { cx } from '@/utils/cx'
import { ChartCard } from './ChartCard'

export const CHART_GRID = 'grid gap-4 grid-cols-[repeat(auto-fill,minmax(min(100%,28rem),1fr))]'

interface RowProps {
  title: string
  detail: string
  /** The middle and right side of the row. */
  summary?: ReactNode
  open: boolean
  onToggle: () => void
  children: ReactNode
}

/** One line that opens to its graphs. */
export function DashboardRow({ title, detail, summary, open, onToggle, children }: RowProps) {
  const id = useId()
  return (
    <li className="border-t border-secondary first:border-t-0">
      <h3 className="font-sans">
        <button type="button" aria-expanded={open} aria-controls={open ? id : undefined} onClick={onToggle} className="group flex w-full items-center gap-6 rounded-lg py-4 text-left outline-focus-ring focus-visible:outline-2">
          <span className="min-w-0 flex-1">
            <span className="block truncate text-md font-medium text-primary">{title}</span>
            <span className="block truncate text-sm font-normal text-tertiary">{detail}</span>
          </span>
          {summary}
          <ChevronDown aria-hidden className={cx('size-5 shrink-0 text-fg-quaternary transition-transform duration-200 ease-out group-hover:text-fg-secondary', open && 'rotate-180')} />
        </button>
      </h3>
      {open && <div id={id} className="flex animate-in flex-col gap-4 pt-1 pb-7 duration-200 ease-out fade-in slide-in-from-top-1">{children}</div>}
    </li>
  )
}

interface Props {
  project: Project
  health: Health
  range: Range
  asTable: boolean
  open: boolean
  onToggle: () => void
}

/** The line of every app would be too much every two seconds, so a live dashboard keeps the last hour here. */
const rowRange = (range: Range): Range => (range === 'LIVE' ? 'HOUR' : range)

export function AppRow({ project, health, range, asTable, open, onToggle }: Props) {
  const kind = project.platform === 'REACT' ? 'PAGE' : 'SERVER'
  const period = rowRange(range)
  const numbers = useQuery({
    queryKey: ['performance', project.id, kind, period],
    queryFn: () => api.performance(project.id, kind, period),
    refetchInterval: RELOAD_MS,
    placeholderData: keepPreviousData,
  })
  const total = numbers.data?.total
  const speed = total?.count ? `${kind === 'PAGE' ? 'opens in' : 'answers in'} ${duration(total.typicalMs)}` : numbers.isPending ? '' : kind === 'PAGE' ? 'no visits' : 'no requests'
  return (
    <DashboardRow
      title={project.name}
      detail={PLATFORM_NAMES[project.platform]}
      open={open}
      onToggle={onToggle}
      summary={
        <>
          <span className="hidden w-[24%] shrink-0 @3xl:block"><Spark values={numbers.data?.points.map(({ count }) => count) ?? []} /></span>
          <span className="hidden w-36 shrink-0 text-right text-sm font-normal text-tertiary tabular-nums @xl:block">{speed}</span>
          <span className="w-36 shrink-0 font-normal"><HealthMark health={health} words /></span>
        </>
      }
    >
      <div className={CHART_GRID}>
        {readyMadeCharts(project).map((chart) => <ChartCard key={`${chart.type} ${chart.metric}`} {...{ chart, project, range, asTable }} showApp={false} />)}
      </div>
    </DashboardRow>
  )
}
