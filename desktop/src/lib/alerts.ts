import { duration, percent } from './performance'
import type { AlertKind, Platform } from './types'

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

export const ALERT_WORDS: Record<AlertKind, AlertWords> = {
  SLOW: { problem: 'is slow', limitLabel: 'Slower than (seconds)', suggested: '1', most: 600, factor: 1_000, format: duration },
  FAILING: { problem: 'fails often', limitLabel: 'More than (percent of requests)', suggested: '5', most: 99, factor: 1, format: percent },
}

/** The limit in the unit of the server, or null when the text is not a usable number. */
export function readLimit(kind: AlertKind, text: string): number | null {
  const { most, factor } = ALERT_WORDS[kind]
  const value = /^\d+([.,]\d+)?$/.test(text.trim()) ? Number(text.trim().replace(',', '.')) : 0
  return value > 0 && value <= most ? value * factor : null
}

export function limitText(kind: AlertKind, threshold: number, platform: Platform): string {
  const limit = ALERT_WORDS[kind].format(threshold)
  if (kind === 'FAILING') return `More than ${limit} of requests fail`
  return `${platform === 'REACT' ? 'Pages take' : 'Answers take'} longer than ${limit}`
}
