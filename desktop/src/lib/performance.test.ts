import { expect, it } from 'vitest'
import { filtersFor, kindFor, score, DEFAULT_PERFORMANCE, duration, evenTicks, percent, requestQuery, share, liveTicks } from './performance'

it('writes times shortly', () => {
  expect([0, 0.04, 0.44, 85.4, 1_250, 90_000].map(duration)).toEqual(['0 ms', '<0.1 ms', '0.4 ms', '85 ms', '1.25 s', '1.5 min'])
})

it('makes even scales', () => {
  expect(evenTicks(1_510)).toEqual([0, 500, 1_000, 1_500, 2_000])
  expect(evenTicks(10)).toEqual([0, 5, 10])
  expect(evenTicks(1).at(-1)).toBe(1)
})

it('writes shares, also of nothing', () => {
  expect(percent(share(1, 30))).toBe('3.3%')
  expect(percent(share(0, 0))).toBe('0%')
})

it('asks for the selected moment and endpoint', () => {
  const query = new URLSearchParams(
    requestQuery({ ...DEFAULT_PERFORMANCE, endpoint: 'GET /a?b', moment: { from: 0, to: 60_000 } }, 3, 'SERVER'),
  )
  expect(query.get('from')).toBe('1970-01-01T00:00:00.000Z')
  expect(query.get('to')).toBe('1970-01-01T00:01:00.000Z')
  expect(query.get('endpoint')).toBe('GET /a?b')
})

it('asks for the whole period without a moment', () => {
  const query = new URLSearchParams(requestQuery(DEFAULT_PERFORMANCE, 3, 'PAGE', 3_600_000))
  expect(query.get('from')).toBe('1970-01-01T00:00:00.000Z')
  expect(query.has('endpoint')).toBe(false)
})

it('forgets what was selected in another app', () => {
  const filters = { ...DEFAULT_PERFORMANCE, projectId: 3, endpoint: 'GET /a', range: 'DAY' as const }
  expect(filtersFor(filters, 3)).toBe(filters)
  expect(filtersFor(filters, 4)).toMatchObject({ projectId: 4, endpoint: null, range: 'DAY' })
})

it('opens a tab that the app has', () => {
  expect(kindFor('REACT', 'DATABASE')).toBe('PAGE')
  expect(kindFor('FASTAPI', 'PAGE')).toBe('SERVER')
  expect(kindFor('FASTAPI', 'EXTERNAL')).toBe('EXTERNAL')
})

it('writes scores with two digits', () => expect(score(0.9)).toBe('0.90'))

it('marks the start, the middle and the end of a live graph', () => {
  const times = Array.from({ length: 60 }, (_, index) => index * 2_000)
  expect(liveTicks(times)).toEqual([
    { time: 0, text: '2 min ago' },
    { time: 60_000, text: '1 min ago' },
    { time: 118_000, text: 'Now' },
  ])
  expect(liveTicks([])).toEqual([])
})
