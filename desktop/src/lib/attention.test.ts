import { expect, it } from 'vitest'
import { findConcerns, headline, healthOf } from './attention'
import type { AlertRule, Project, Uptime, UptimeCheck } from './types'

const NOW = Date.parse('2026-12-28T12:00:00Z')
const minutesAgo = (minutes: number) => new Date(NOW - minutes * 60_000).toISOString()

const project = (minutes: number | null): Project => ({
  id: 1, name: 'Billing', platform: 'FASTAPI', appPackages: [], storeLogs: true, keys: [],
  arrivals: minutes === null ? [] : [{ signal: 'METRICS', lastAt: minutesAgo(minutes) }],
})
const rule = (kind: AlertRule['kind'], more: Partial<AlertRule> = {}): AlertRule => ({
  id: 7, projectId: 1, projectName: 'Billing', platform: 'FASTAPI', checkName: null, kind, threshold: 5, active: true, firingSince: minutesAgo(3), ...more,
})
const check = (more: Partial<UptimeCheck> = {}): Uptime => ({
  points: [],
  check: { id: 4, projectId: 1, projectName: 'Billing', name: 'Health page', url: 'http://localhost', active: true, up: false, checkedAt: minutesAgo(1), durationMs: null, problem: 'No answer', ...more },
})
const numbers = (count: number, failed: number) => ({ projectId: 1, name: 'Billing', platform: 'FASTAPI' as const, kind: 'SERVER' as const, count, failed, perSecond: 1, slowestMs: 10, apdex: 1 })

const find = (facts: Partial<Parameters<typeof findConcerns>[0]>, app = project(1)) =>
  findConcerns({ projects: [app], rules: [], uptime: [], apps: [], ...facts }, NOW)

it('finds nothing in a healthy app', () => {
  const found = find({ rules: [rule('SLOW', { firingSince: null })], uptime: [check({ up: true })], apps: [numbers(100, 4)] })
  expect(found).toEqual([])
  expect(healthOf(project(1), found, NOW)).toBe('ok')
})

it('needs enough requests before it calls an app failing', () => {
  expect(find({ apps: [numbers(19, 19)] })).toEqual([])
  expect(find({ apps: [numbers(20, 1)] })[0]?.title).toBe('5% of requests failed')
})

it('says one problem only once', () => {
  expect(find({ rules: [rule('FAILING')], apps: [numbers(100, 50)] }).map(({ title }) => title)).toEqual(['Billing fails often'])
  expect(find({ rules: [rule('DOWN', { checkName: 'Health page' })], uptime: [check()] }).map(({ title }) => title)).toEqual(['Health page is down'])
})

it('ignores paused alerts and checks', () => {
  expect(find({ rules: [rule('SLOW', { active: false })], uptime: [check({ active: false })] })).toEqual([])
})

it('shows the worst state of an app that has several problems', () => {
  const stopped = project(10)
  const found = find({ rules: [rule('SLOW', { threshold: 1_000 })], uptime: [check()] }, stopped)
  expect(found.map(({ health }) => health)).toEqual(['failing', 'slow', 'silent'])
  expect(healthOf(stopped, found, NOW)).toBe('failing')
})

it('does not worry about an app that was never connected', () => {
  const fresh = project(null)
  expect(find({}, fresh)).toEqual([])
  expect(healthOf(fresh, [], NOW)).toBe('waiting')
})

it('counts in words that read well', () => {
  expect([0, 1, 3, 12].map(headline)).toEqual(['Nothing needs you right now', 'One thing needs you', 'Three things need you', '12 things need you'])
})
