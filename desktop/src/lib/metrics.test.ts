import { expect, it } from 'vitest'
import { chartWords, holdLevel, knownFirst, measuredNow, metricScale, readyMadeCharts, withoutSingleGaps } from './metrics'
import type { Project } from './types'

const show = (name: string, unit: string, value: number) => {
  const { convert, format } = metricScale(name, unit)
  return format(convert(value))
}

it('shows values in units that people know', () => {
  expect(show('jvm.memory.used', 'By', 68_087_808)).toBe('68 MB')
  expect(show('jvm.memory.used', 'By', 2_500_000_000)).toBe('2.5 GB')
  expect(show('jvm.cpu.recent_utilization', '1', 0.125)).toBe('13%')
  expect(show('jvm.gc.duration', 's', 0.004)).toBe('4 ms')
  expect(show('orders.waiting', '1', 12)).toBe('12')
})

it('gives each app a dashboard with what it can measure', () => {
  const project = (platform: Project['platform']) => ({ id: 3, platform }) as Project
  expect(readyMadeCharts(project('REACT'))).toHaveLength(3)
  expect(readyMadeCharts(project('FASTAPI')).at(3)).toEqual({ projectId: 3, type: 'METRIC', metric: 'process.memory.usage' })
})

it('keeps the name of an unknown metric', () => {
  expect(chartWords({ projectId: 1, type: 'METRIC', metric: 'orders.created' }, 'SPRING_BOOT').title).toBe('orders.created')
})

it('puts known metrics first', () => {
  expect(knownFirst(['a.count', 'jvm.class.count', 'jvm.memory.used'])).toEqual(['jvm.memory.used', 'a.count', 'jvm.class.count'])
})

it('closes gaps of one step only', () => {
  const points = [1, null, 2, null, null, 3].map((value, index) => ({ time: String(index), value }))
  expect(withoutSingleGaps(points).map(({ value }) => value)).toEqual([1, 2, null, null, 3])
})

it('holds a level between measurements, but not through a long silence', () => {
  const values = [null, 5, null, null, null, null, 6, null, null, null, null, null, null, null, 7, null]
  const points = values.map((value, index) => ({ time: String(index), value }))
  expect(holdLevel(points).map(({ value }) => value)).toEqual([null, 5, 5, 5, 5, 5, 6, null, null, null, null, null, null, null, 7, null])
  expect(measuredNow(points)).toBe(7)
  expect(measuredNow(points.slice(0, 14).concat(points.slice(7, 14)))).toBeNull()
  expect(measuredNow([])).toBeNull()
})
