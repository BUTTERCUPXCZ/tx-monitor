import { expect, it } from 'vitest'
import { buildTimeline, slowestRow } from './trace'
import type { TraceStep } from './types'

const step = (spanId: string, parentId: string, from: number, durationMs: number): TraceStep => ({
  spanId,
  parentId,
  projectId: 1,
  projectName: 'Orders',
  kind: 'INTERNAL',
  name: spanId,
  endpoint: spanId,
  startedAt: new Date(from).toISOString(),
  durationMs,
  failed: false,
  status: 0,
  attributes: {},
})

it('puts steps inside their parents and finds the slow one', () => {
  const rows = buildTimeline([step('a', '', 1000, 100), step('b', 'a', 1010, 80), step('c', 'b', 1020, 10), step('d', 'a', 1095, 5)])
  expect(rows.map((row) => [row.step.spanId, row.depth, row.left, row.width, row.ownMs])).toEqual([
    ['a', 0, 0, 100, 15],
    ['b', 1, 10, 80, 70],
    ['c', 2, 20, 10, 10],
    ['d', 1, 95, 5, 5],
  ])
  expect(slowestRow(rows)?.step.spanId).toBe('b')
})

it('counts steps at the same time once', () => {
  const rows = buildTimeline([step('a', '', 0, 100), step('b', 'a', 10, 50), step('c', 'a', 20, 50)])
  expect(rows[0]?.ownMs).toBe(40)
})

it('shows steps without a saved parent at the top', () => {
  expect(buildTimeline([step('a', 'missing', 0, 10), step('b', 'b', 0, 0)]).map((row) => row.depth)).toEqual([0, 0])
})
