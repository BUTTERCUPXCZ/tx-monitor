import { expect, it } from 'vitest'
import { parseRoute, type Route, toHash } from './route'

it.each<Route>([{ view: 'issues' }, { view: 'issue', id: 12 }, { view: 'performance' }, { view: 'dashboards' }, { view: 'alerts' }, { view: 'uptime' }, { view: 'ai' }, { view: 'logs' }, { view: 'trace', traceId: 'a1'.repeat(16) }, { view: 'projects', id: undefined }, { view: 'projects', id: 3 }, { view: 'settings' }])(
  'round-trips %o',
  (route) => expect(parseRoute(toHash(route))).toEqual(route),
)

it('falls back to the issue list', () => {
  expect(parseRoute('')).toEqual({ view: 'issues' })
  expect(parseRoute('#/issues/abc')).toEqual({ view: 'issues' })
  expect(parseRoute('#/traces/abc')).toEqual({ view: 'issues' })
  expect(parseRoute('#/other')).toEqual({ view: 'issues' })
})
