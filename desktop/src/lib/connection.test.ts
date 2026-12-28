import { expect, it } from 'vitest'
import type { Signal } from './arrival'
import { connectionOf, setupCommand, signalsOf } from './connection'

const NOW = Date.parse('2026-12-28T12:00:00Z')
const after = (minutes: number, ...signals: Signal[]) =>
  connectionOf({ arrivals: signals.map((signal) => ({ signal, lastAt: new Date(NOW - minutes * 60_000).toISOString() })) }, NOW).state

it('tells a stopped app from one that nobody uses', () => {
  expect(after(0)).toBe('waiting')
  expect(after(1, 'REQUESTS', 'METRICS')).toBe('connected')
  expect(after(5, 'REQUESTS', 'METRICS')).toBe('silent')
  expect(after(5, 'REQUESTS')).toBe('quiet')
})

it('does not wait for data that a React app never sends', () => {
  expect(signalsOf('REACT').map(({ signal }) => signal)).toEqual(['REQUESTS', 'ERRORS'])
  expect(signalsOf('FASTAPI')).toHaveLength(4)
})

it('fills in the setup command', () => {
  expect(setupCommand('FASTAPI', 'http://localhost:8090', 'txm_1', true)).toBe(
    'curl -fsSL http://localhost:8090/connect.sh | bash -s -- http://localhost:8090 fastapi txm_1 --live',
  )
  expect(setupCommand('REACT', 'http://localhost:8090', 'txm_1', true)).toMatch(/ react txm_1$/)
})
