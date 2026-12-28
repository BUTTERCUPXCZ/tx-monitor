import { expect, it } from 'vitest'
import { describePlace, readableTitle, readSteps, splitDetails } from './words'

it('names common details and leaves out a repeated address', () => {
  const { common, technical } = splitDetails({ 'http.route': '/duty', 'url.path': '/duty', 'telemetry.sdk.name': 'opentelemetry' })
  expect(common).toEqual([['Endpoint', '/duty']])
  expect(technical).toEqual([['telemetry.sdk.name', 'opentelemetry']])
})

it('describes a place with and without a line', () => {
  const frame = { function: 'duty', file: 'main.py', line: 22, column: null, inApp: true }
  expect(describePlace(frame)).toBe('main.py, line 22')
  expect(describePlace({ ...frame, line: null })).toBe('main.py')
})

it('adds the error type only to messages that are too short', () => {
  expect(readableTitle("'8528.52'", 'KeyError')).toBe("KeyError: '8528.52'")
  expect(readableTitle('No rate for route', 'java.lang.IllegalStateException')).toBe('No rate for route')
  expect(readableTitle('java.lang.NullPointerException', 'java.lang.NullPointerException')).toBe('NullPointerException')
  expect(readableTitle('timeout', null)).toBe('timeout')
})

it('reads the steps before an error and skips broken lines', () => {
  const attributes = { 'txmonitor.steps': '2026-12-28T06:00:00.000Z click button "Save"\nbroken\n2026-12-28T06:00:01.000Z request GET /duty 500' }
  expect(readSteps(attributes)).toEqual([
    { time: '2026-12-28T06:00:00.000Z', action: 'Clicked', text: 'button "Save"' },
    { time: '2026-12-28T06:00:01.000Z', action: 'Sent a request', text: 'GET /duty 500' },
  ])
  expect(splitDetails(attributes).technical).toEqual([])
  expect(readSteps({})).toEqual([])
})
