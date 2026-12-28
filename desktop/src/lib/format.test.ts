import { expect, it } from 'vitest'
import { shortType, timeAgo } from './format'

const now = Date.parse('2026-12-28T12:00:00Z')

it.each([
  ['2026-12-28T12:00:20Z', 'just now'],
  ['2026-12-28T11:59:30Z', 'just now'],
  ['2026-12-28T11:58:10Z', '1 minute ago'],
  ['2026-12-28T09:00:00Z', '3 hours ago'],
  ['2026-12-27T11:00:00Z', 'yesterday'],
])('shows %s as %s', (time, expected) => {
  expect(timeAgo(time, now)).toBe(expected)
})

it('shortens type names', () => {
  expect(shortType('java.lang.IllegalStateException')).toBe('IllegalStateException')
  expect(shortType('KeyError')).toBe('KeyError')
})
