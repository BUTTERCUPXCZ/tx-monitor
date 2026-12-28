import { expect, it } from 'vitest'
import { parseRoute, type Route, toHash } from './route'

it.each<Route>([{ view: 'issues' }, { view: 'issue', id: 12 }, { view: 'performance', id: undefined }, { view: 'performance', id: 3 }, { view: 'dashboards' }, { view: 'alerts' }, { view: 'uptime' }, { view: 'traces' }, { view: 'ai' }, { view: 'logs' }, { view: 'trace', traceId: 'a1'.repeat(16) }, { view: 'projects', id: undefined }, { view: 'projects', id: 3 }, { view: 'storage' }, { view: 'settings' }])(
  'round-trips %o',
  (route) => expect(parseRoute(toHash(route))).toEqual(route),
)

it('falls back to a list', () => {
  expect(parseRoute('')).toEqual({ view: 'issues' })
  expect(parseRoute('#/issues/abc')).toEqual({ view: 'issues' })
  expect(parseRoute('#/traces/abc')).toEqual({ view: 'traces' })
  expect(parseRoute('#/other')).toEqual({ view: 'issues' })
})
