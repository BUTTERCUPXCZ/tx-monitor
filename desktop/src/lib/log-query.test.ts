import { expect, it } from 'vitest'
import { DEFAULT_LOG_FILTERS, isLogsNarrowed, logQuery } from './log-query'
import type { Log } from './types'

it('leaves out empty filters', () => {
  expect(logQuery(DEFAULT_LOG_FILTERS)).toBe('range=DAY')
  expect(isLogsNarrowed(DEFAULT_LOG_FILTERS)).toBe(false)
})

it('asks for logs older than the last one', () => {
  const last = { id: 'a1', loggedAt: '2026-12-28T06:00:00.123456Z' } as Log
  const query = new URLSearchParams(logQuery({ search: ' 100% & more ', projectId: '3', level: 'ERROR', range: 'HOUR' }, last))
  expect(Object.fromEntries(query)).toEqual({
    range: 'HOUR',
    q: '100% & more',
    projectId: '3',
    level: 'ERROR',
    before: '2026-12-28T06:00:00.123456Z',
    beforeId: 'a1',
  })
})
