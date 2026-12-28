import type { SpanContext } from '@opentelemetry/api'
import { beforeEach, expect, it } from 'vitest'
import { FailedRequests } from '../src/failed-requests.ts'

const request = (id: string): SpanContext => ({ traceId: id.repeat(32), spanId: id.repeat(16), traceFlags: 1 })
let now = 0
let failed: FailedRequests
beforeEach(() => {
  now = 0
  failed = new FailedRequests(() => now)
})

it('links the error that a request was rejected with, even much later', () => {
  const error = new TypeError('Failed to fetch')
  failed.add(request('a'), error)
  now = 60_000
  expect(failed.findFor(error)).toEqual(request('a'))
  expect(failed.findFor(new Error('Could not load', { cause: error }))).toEqual(request('a'))
})

it('links an error that carries its response or request', () => {
  const response = {}
  const xhr = {}
  failed.add(request('a'), response)
  failed.add(request('b'), xhr)
  expect(failed.findFor(Object.assign(new Error('ky'), { response }))).toEqual(request('a'))
  expect(failed.findFor(Object.assign(new Error('axios'), { request: xhr }))).toEqual(request('b'))
})

it('links an error thrown right after one failed request', () => {
  failed.add(request('a'), {})
  now = 900
  expect(failed.findFor(new Error('Status 500'))).toEqual(request('a'))
})

it('does not guess when it is late, ambiguous or after a new click', () => {
  failed.add(request('a'), {})
  now = 1_100
  expect(failed.findFor(new Error('late'))).toBeUndefined()
  failed.add(request('b'), {})
  failed.add(request('c'), {})
  expect(failed.findFor(new Error('ambiguous'))).toBeUndefined()
  failed.forgetRecent()
  failed.add(request('d'), {})
  failed.forgetRecent()
  expect(failed.findFor(new Error('after a click'))).toBeUndefined()
})

it('survives an error that is its own cause', () => {
  const error: Error = new Error('loop')
  error.cause = error
  expect(failed.findFor(error)).toBeUndefined()
})
