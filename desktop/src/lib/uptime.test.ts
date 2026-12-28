import { expect, it } from 'vitest'
import { isWebAddress, pointText, uptimeText } from './uptime'

const point = (count: number, failed: number, typicalMs: number | null = 12) => ({ time: '', count, failed, typicalMs })

it('never rounds a failure away', () => {
  expect(uptimeText([point(43_200, 1)], 'last 30 days')).toBe('99.99% up in the last 30 days')
  expect(uptimeText([point(60, 0)], 'last hour')).toBe('100% up in the last hour')
  expect(uptimeText([point(3, 3)], 'last hour')).toBe('0% up in the last hour')
  expect(uptimeText([point(0, 0)], 'last hour')).toBe('Not checked in the last hour')
})

it('describes one step', () => {
  expect(pointText(point(1, 0))).toBe('Up, answered in 12 ms')
  expect(pointText(point(1, 1, null))).toBe('Down')
  expect(pointText(point(15, 2))).toBe('2 of 15 checks failed, answered in 12 ms')
})

it('accepts web addresses without a password', () => {
  expect(isWebAddress('http://localhost:8181/health')).toBe(true)
  for (const bad of ['localhost:8181', 'ftp://x', 'http://me:pw@x', '']) expect(isWebAddress(bad)).toBe(false)
})
