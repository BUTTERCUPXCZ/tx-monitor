import { expect, it } from 'vitest'
import { DEFAULT_TRACE_FILTERS, isTracesNarrowed, traceQuery } from './trace-query'

it('leaves out what is not chosen', () => {
  expect(traceQuery(DEFAULT_TRACE_FILTERS)).toBe('range=DAY&failedOnly=false&slowestFirst=false&offset=0')
  expect(isTracesNarrowed({ ...DEFAULT_TRACE_FILTERS, search: ' ', slowestFirst: true })).toBe(false)
})

it('asks for exactly what is chosen', () => {
  const filters = { ...DEFAULT_TRACE_FILTERS, search: ' GET /a&b ', projectId: '3', minMs: '500', failedOnly: true }
  expect(traceQuery(filters, 50)).toBe('range=DAY&failedOnly=true&slowestFirst=false&offset=50&q=GET+%2Fa%26b&projectId=3&minMs=500')
  expect(isTracesNarrowed(filters)).toBe(true)
})
