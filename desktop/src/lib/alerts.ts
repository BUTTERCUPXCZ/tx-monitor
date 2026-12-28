import { duration, percent } from './performance'
import type { Alert, AlertKind, AlertRule, Platform } from './types'

interface AlertWords {
  /** Follows the name of the app. */
  problem: string
  limitLabel: string
  suggested: string
  most: number
  /** From the typed number to what the server compares. */
  factor: number
  format: (value: number) => string
}

const checks = (value: number) => (value === 1 ? '1 failed check' : `${value} failed checks in a row`)

export const ALERT_WORDS: Record<AlertKind, AlertWords> = {
  SLOW: { problem: 'is slow', limitLabel: 'Slower than (seconds)', suggested: '1', most: 600, factor: 1_000, format: duration },
  FAILING: { problem: 'fails often', limitLabel: 'More than (percent of requests)', suggested: '5', most: 99, factor: 1, format: percent },
  DOWN: { problem: 'is down', limitLabel: 'Failed checks in a row', suggested: '2', most: 60, factor: 1, format: checks },
}

/** The limit in the unit of the server, or null when the text is not a usable number. */
export function readLimit(kind: AlertKind, text: string): number | null {
  const { most, factor } = ALERT_WORDS[kind]
  const value = /^\d+([.,]\d+)?$/.test(text.trim()) ? Number(text.trim().replace(',', '.')) : 0
  const possible = value > 0 && value <= most && (kind !== 'DOWN' || Number.isInteger(value))
  return possible ? value * factor : null
}

export function limitText(kind: AlertKind, threshold: number, platform: Platform): string {
  const limit = ALERT_WORDS[kind].format(threshold)
  if (kind === 'DOWN') return `After ${limit}`
  if (kind === 'FAILING') return `More than ${limit} of requests fail`
  return `${platform === 'REACT' ? 'Pages take' : 'Answers take'} longer than ${limit}`
}

/** Whom an alert is about: an uptime check has its own name. */
export const subjectOf = ({ checkName, projectName }: Pick<Alert | AlertRule, 'checkName' | 'projectName'>) => checkName ?? projectName

export function outcomeText({ kind, worst, threshold }: Pick<Alert, 'kind' | 'worst' | 'threshold'>): string {
  const { format } = ALERT_WORDS[kind]
  return kind === 'DOWN' ? format(worst) : `Up to ${format(worst)}, the limit was ${format(threshold)}`
}
