import { expect, it } from 'vitest'
import { appColors, buildTimeline, slowestRow, treeLines, visibleRows } from './trace'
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

it('folds a step with everything inside it', () => {
  const rows = buildTimeline([step('a', '', 0, 100), step('b', 'a', 10, 50), step('c', 'b', 20, 10), step('d', 'a', 70, 10)])
  expect(rows.map(({ inside }) => inside)).toEqual([3, 1, 0, 0])
  const names = (...folded: string[]) => visibleRows(rows, new Set(folded)).map((row) => row.step.spanId)
  expect(names()).toEqual(['a', 'b', 'c', 'd'])
  expect(names('b')).toEqual(['a', 'b', 'd'])
  expect(names('a', 'b')).toEqual(['a'])
})

it('gives an app the same colour in any order', () => {
  const one = step('a', '', 0, 1)
  const two = { ...step('b', 'a', 0, 1), projectId: 2 }
  expect(appColors([one, two])).toEqual(appColors([two, one]))
})

it('connects steps with the ones that follow on the same level', () => {
  const rows = buildTimeline([step('a', '', 0, 100), step('b', 'a', 10, 50), step('c', 'b', 20, 10), step('d', 'a', 70, 10), step('e', 'd', 71, 1)])
  expect(rows.map((row) => row.step.spanId)).toEqual(['a', 'b', 'c', 'd', 'e'])
  expect(treeLines(rows)).toEqual([[], [true], [true, false], [false], [false, false]])
})
