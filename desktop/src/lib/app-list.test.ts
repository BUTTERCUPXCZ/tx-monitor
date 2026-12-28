import { expect, it } from 'vitest'
import { type AppPerformance, appValue, sortApps } from './app-list'
import { perSecond } from './performance'

const app = (name: string, part: Partial<AppPerformance> = {}): AppPerformance => ({
  projectId: 1, name, platform: 'FASTAPI', kind: 'SERVER', count: 10, failed: 1, perSecond: 2, slowestMs: 50, apdex: 1, ...part,
})
const quiet = app('Quiet', { count: 0, failed: 0, perSecond: 0, slowestMs: null, apdex: null })
const names = (apps: AppPerformance[]) => apps.map(({ name }) => name)

it('keeps apps without data at the end', () => {
  const apps = [quiet, app('Fast'), app('Slow', { slowestMs: 900 })]
  expect(names(sortApps(apps, 'slowest', true))).toEqual(['Slow', 'Fast', 'Quiet'])
  expect(names(sortApps(apps, 'slowest', false))).toEqual(['Fast', 'Slow', 'Quiet'])
  expect(names(sortApps(apps, 'name', true))).toEqual(['Slow', 'Quiet', 'Fast'])
})

it('has no error rate for page loads', () => {
  expect(appValue(app('Server'), 'failed')).toBe(10)
  expect(appValue(app('Web', { kind: 'PAGE', failed: 0 }), 'failed')).toBeNull()
})

it('writes small rates', () => expect([0.004, 0.028, 3.456, 1_234.5].map(perSecond)).toEqual(['<0.01', '0.03', '3.46', '1,235']))
