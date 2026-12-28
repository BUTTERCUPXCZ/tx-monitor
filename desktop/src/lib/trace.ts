import { formatCount } from './format'
import type { TraceStep } from './types'

export interface TimelineRow {
  step: TraceStep
  /** How deep the step is inside other steps. */
  depth: number
  /** Position and size of the bar in percent of the whole request. */
  left: number
  width: number
  /** Time that no inner step explains. */
  ownMs: number
  /** How many steps are inside, at any depth. */
  inside: number
}

const start = (step: TraceStep) => Date.parse(step.startedAt)

/** From the first start to the last end. Work can go on after the answer was sent. */
export const traceLength = (steps: TraceStep[]) => Math.max(...steps.map((step) => start(step) + step.durationMs)) - Math.min(...steps.map(start))

/** Orders steps as they contain each other. A step whose parent was not saved stands at the top. */
export function buildTimeline(steps: TraceStep[]): TimelineRow[] {
  const known = new Set(steps.map((step) => step.spanId))
  const inner = new Map<string, TraceStep[]>()
  for (const step of steps) {
    const parent = known.has(step.parentId) && step.parentId !== step.spanId ? step.parentId : ''
    inner.set(parent, [...(inner.get(parent) ?? []), step])
  }
  const first = Math.min(...steps.map(start))
  const total = traceLength(steps) || 1
  const rows: TimelineRow[] = []
  const add = (step: TraceStep, depth: number) => {
    const children = inner.get(step.spanId) ?? []
    const row: TimelineRow = {
      step,
      depth,
      left: ((start(step) - first) / total) * 100,
      width: (step.durationMs / total) * 100,
      ownMs: ownTime(step, children),
      inside: 0,
    }
    rows.push(row)
    const before = rows.length
    children.forEach((child) => add(child, depth + 1))
    row.inside = rows.length - before
  }
  inner.get('')?.forEach((step) => add(step, 0))
  return rows
}

/** Steps inside can run at the same time, so shared time is taken off only once. */
function ownTime(step: TraceStep, children: TraceStep[]): number {
  const end = start(step) + step.durationMs
  let covered = 0
  let reached = start(step)
  for (const child of [...children].sort((a, b) => start(a) - start(b))) {
    const from = Math.max(reached, start(child))
    const to = Math.min(end, start(child) + child.durationMs)
    if (to > from) {
      covered += to - from
      reached = to
    }
  }
  return step.durationMs - covered
}

/** Leaves out everything inside the folded steps. */
export function visibleRows(rows: TimelineRow[], folded: ReadonlySet<string>): TimelineRow[] {
  let hiddenUntil = 0
  return rows.filter(({ step, inside }, index) => {
    if (index < hiddenUntil) return false
    if (folded.has(step.spanId)) hiddenUntil = index + 1 + inside
    return true
  })
}

/**
 * The connecting lines before each row, one for every level it is inside. True means that the line
 * goes on below, because more steps of that level follow.
 */
export function treeLines(rows: TimelineRow[]): boolean[][] {
  const follows: boolean[] = []
  return rows
    .toReversed()
    .map(({ depth }) => {
      const lines = Array.from({ length: depth }, (_, level) => follows[level + 1] ?? false)
      follows.length = Math.min(follows.length, depth + 1)
      follows[depth] = true
      return lines
    })
    .toReversed()
}

const APP_COLORS = ['var(--chart-main)', 'var(--chart-fourth)', 'var(--chart-third)', 'var(--chart-second)']

/** A colour for each app in the request. More apps than colours share grey, and their names tell them apart. */
export function appColors(steps: TraceStep[]): Map<number, string> {
  const ids = [...new Set(steps.map((step) => step.projectId))].sort((a, b) => a - b)
  return new Map(ids.map((id, index) => [id, APP_COLORS[index] ?? 'var(--color-fg-quaternary)']))
}

/** The step to look at first: the one that took the most time by itself. */
export const slowestRow = (rows: TimelineRow[]) =>
  rows.reduce<TimelineRow | undefined>((slowest, row) => (slowest && slowest.ownMs >= row.ownMs ? slowest : row), undefined)

const tokens = (value: string | undefined) => formatCount(Number(value ?? 0))

const tokensText = (attributes: Record<string, string>) =>
  `${tokens(attributes['gen_ai.usage.input_tokens'])} tokens in, ${tokens(attributes['gen_ai.usage.output_tokens'])} out`

/** What a step is, in plain words. */
export function describeStep({ kind, attributes, projectName, name, endpoint }: TraceStep): { title: string; text: string } {
  const database = attributes['db.system.name']
  if (kind === 'AI') return { title: `AI model (${endpoint})`, text: tokensText(attributes) }
  if (kind === 'PAGE') return { title: 'Page load', text: endpoint }
  if (kind === 'SERVER') return { title: projectName, text: endpoint }
  if (database) return { title: `Database (${database})`, text: attributes['db.query.text'] ?? name }
  if (kind === 'CLIENT') return { title: 'Request to another app', text: endpoint }
  if (kind === 'PRODUCER') return { title: 'Sent a message', text: name }
  if (kind === 'CONSUMER') return { title: 'Handled a message', text: name }
  return { title: 'Work inside the app', text: name }
}
