import { type LogRecord, trace } from '@opentelemetry/api'
import { expect, it, vi } from 'vitest'
import { FailedRequests } from '../src/failed-requests.ts'
import type { PrivacyOptions } from '../src/options.ts'
import { Reporter } from '../src/reporter.ts'
import { Steps } from '../src/steps.ts'

function setUp(privacy: PrivacyOptions = {}) {
  const sent: LogRecord[] = []
  const clock = { now: 0 }
  const steps = new Steps(() => new Date(0))
  const failedRequests = new FailedRequests(() => clock.now)
  const reporter = new Reporter({ logger: { emit: (record) => sent.push(record) }, steps, failedRequests, privacy, page: () => '/quotes', now: () => clock.now })
  return { sent, clock, steps, failedRequests, reporter }
}

it('sends the error with its page, steps and failed request', () => {
  const { sent, steps, failedRequests, reporter } = setUp()
  const request = { traceId: 'a'.repeat(32), spanId: 'b'.repeat(16), traceFlags: 1 }
  steps.add('click', 'button save')
  failedRequests.add(request, {})
  reporter.report(new RangeError('Too heavy'), 'App › Form')
  expect(sent[0]?.attributes).toMatchObject({
    'exception.type': 'RangeError',
    'exception.message': 'Too heavy',
    'url.path': '/quotes',
    'txmonitor.steps': '1970-01-01T00:00:00.000Z click button save',
    'txmonitor.components': 'App › Form',
  })
  expect(trace.getSpanContext(sent[0]!.context!)).toEqual(request)
})

it('sends the same error object once', () => {
  const { sent, reporter } = setUp()
  const error = new Error('once')
  reporter.report(error)
  reporter.report(error)
  expect(sent).toHaveLength(1)
})

it('does not send the content of thrown objects', () => {
  const { sent, reporter } = setUp()
  reporter.report({ email: 'maria@example.com' })
  reporter.report(null)
  expect(sent).toHaveLength(1)
  expect(JSON.stringify(sent[0]?.attributes)).not.toContain('maria')
})

it('follows ignoreErrors and beforeSend', () => {
  const { sent, reporter } = setUp({
    ignoreErrors: ['ResizeObserver'],
    beforeSend: (error) => (error.message === 'drop' ? null : { ...error, message: 'changed' }),
  })
  for (const message of ['ResizeObserver loop', 'drop', 'keep']) reporter.report(new Error(message))
  expect(sent.map((record) => record.attributes?.['exception.message'])).toEqual(['changed'])
})

it('limits an error loop, then sends again', () => {
  const { sent, clock, reporter } = setUp()
  for (let i = 0; i < 100; i++) reporter.report(new Error(`loop ${i}`))
  expect(sent).toHaveLength(30)
  clock.now = 60_001
  reporter.report(new Error('later'))
  expect(sent).toHaveLength(31)
})

it('never throws into the app', () => {
  const warn = vi.spyOn(console, 'warn').mockImplementation(() => {})
  const { reporter } = setUp({ beforeSend: () => { throw new Error('bug in beforeSend') } })
  expect(() => reporter.report(new Error('x'))).not.toThrow()
  expect(warn).toHaveBeenCalled()
})
