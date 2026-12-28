import type { AppPerformance } from './app-list'
import { ALERT_WORDS, limitText, subjectOf } from './alerts'
import { connectionOf } from './connection'
import { percent, share } from './performance'
import type { Route } from './route'
import type { AlertRule, Project, Uptime } from './types'

export type Health = 'ok' | 'slow' | 'failing' | 'silent' | 'waiting' | 'quiet'

/** Something that needs a person now. Open issues are counted apart, because they can be marked as fixed. */
export interface Concern {
  key: string
  projectId: number
  health: Exclude<Health, 'ok'>
  app: string
  title: string
  detail: string
  /** Null when only the last hour is known. */
  since: string | null
  target: Route
}

interface Facts {
  projects: Project[]
  rules: AlertRule[]
  uptime: Uptime[]
  /** The numbers of the last hour. */
  apps: AppPerformance[]
}

/** Without an own alert, an app counts as failing from here. A few requests prove nothing. */
const MANY_FAILED_PERCENT = 5
const ENOUGH_REQUESTS = 20

/** The worst first within one app: down or failing, then slow, then silent. */
export function findConcerns({ projects, rules, uptime, apps }: Facts, now: number): Concern[] {
  const firing = rules.filter(({ active, firingSince }) => active && firingSince !== null)
  return projects.flatMap((project) => {
    const { id: projectId, name: app, platform } = project
    const own = firing.filter((rule) => rule.projectId === projectId)
    const performance: Route = { view: 'performance', id: projectId }

    const alerts = own.map((rule): Concern => ({
      key: `alert-${rule.id}`,
      projectId,
      health: rule.kind === 'SLOW' ? 'slow' : 'failing',
      app,
      title: `${subjectOf(rule)} ${ALERT_WORDS[rule.kind].problem}`,
      detail: `Your alert: ${limitText(rule.kind, rule.threshold, platform).replace(/^./, (letter) => letter.toLowerCase())}.`,
      since: rule.firingSince,
      target: rule.kind === 'DOWN' ? { view: 'uptime' } : performance,
    }))

    const down = uptime.flatMap(({ check }): Concern[] => {
      const known = own.some(({ kind, checkName }) => kind === 'DOWN' && checkName === check.name)
      if (check.projectId !== projectId || !check.active || check.up !== false || known) return []
      return [{ key: `check-${check.id}`, projectId, health: 'failing', app, title: `${check.name} is down`, detail: check.problem ?? 'The last check got no good answer.', since: null, target: { view: 'uptime' } }]
    })

    const numbers = apps.find((candidate) => candidate.projectId === projectId)
    const failed = numbers ? share(numbers.failed, numbers.count) : 0
    const failing = numbers && numbers.count >= ENOUGH_REQUESTS && failed >= MANY_FAILED_PERCENT && !own.some(({ kind }) => kind === 'FAILING')
    const failures: Concern[] = failing
      ? [{ key: `failing-${projectId}`, projectId, health: 'failing', app, title: `${percent(failed)} of requests failed`, detail: 'Counted over the last hour.', since: null, target: performance }]
      : []

    const { state, lastAt } = connectionOf(project, now)
    const silence: Concern[] = state === 'silent' && lastAt !== null
      ? [{ key: `silent-${projectId}`, projectId, health: 'silent', app, title: 'Stopped sending data', detail: 'The app has stopped, or was started without the settings for TX Monitor.', since: new Date(lastAt).toISOString(), target: { view: 'projects', id: projectId } }]
      : []

    return [...alerts, ...down, ...failures, ...silence].sort((a, b) => ORDER.indexOf(a.health) - ORDER.indexOf(b.health))
  })
}

const ORDER: Health[] = ['failing', 'slow', 'silent']

export function healthOf(project: Project, concerns: Concern[], now: number): Health {
  const worst = concerns.find(({ projectId }) => projectId === project.id)
  if (worst) return worst.health
  const { state } = connectionOf(project, now)
  return state === 'waiting' || state === 'quiet' ? state : 'ok'
}

export const HEALTH_WORDS: Record<Health, string> = {
  ok: 'Running well',
  slow: 'Slow',
  failing: 'Failing',
  silent: 'No data',
  waiting: 'Waiting for data',
  quiet: 'No recent data',
}

const NUMBERS = ['Nothing', 'One', 'Two', 'Three', 'Four', 'Five', 'Six', 'Seven', 'Eight', 'Nine', 'Ten']

export function headline(count: number): string {
  if (count === 0) return 'Nothing needs you right now'
  return `${NUMBERS[count] ?? count.toLocaleString('en')} ${count === 1 ? 'thing needs' : 'things need'} you`
}
