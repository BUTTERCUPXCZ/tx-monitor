import type { Signal } from './arrival'
import type { Platform, Project } from './types'

export type ConnectionState = 'waiting' | 'connected' | 'silent' | 'quiet'

export interface AppConnection {
  state: ConnectionState
  /** When anything last arrived, as Unix milliseconds. */
  lastAt: number | null
}

/** Apps measure at least once a minute, so three minutes of silence are not a coincidence. */
const SILENT_AFTER_MS = 180_000

/** React apps send nothing while nobody uses them, so only apps that measure themselves can go silent. */
export function connectionOf({ arrivals }: Pick<Project, 'arrivals'>, now: number): AppConnection {
  if (arrivals.length === 0) return { state: 'waiting', lastAt: null }
  const lastAt = Math.max(...arrivals.map((arrival) => Date.parse(arrival.lastAt)))
  if (now - lastAt < SILENT_AFTER_MS) return { state: 'connected', lastAt }
  return { state: arrivals.some(({ signal }) => signal === 'METRICS') ? 'silent' : 'quiet', lastAt }
}

export const STATE_WORDS: Record<ConnectionState, string> = {
  waiting: 'Waiting for data',
  connected: 'Connected',
  silent: 'No data',
  quiet: 'No recent data',
}

const SIGNAL_WORDS: Record<Signal, string> = { ERRORS: 'Errors', REQUESTS: 'Requests', LOGS: 'Logs', METRICS: 'Memory and CPU' }

/** What an app can send, in the order people look for it. */
export const signalsOf = (platform: Platform): { signal: Signal; name: string }[] =>
  (platform === 'REACT' ? (['REQUESTS', 'ERRORS'] as const) : (['REQUESTS', 'METRICS', 'LOGS', 'ERRORS'] as const)).map((signal) => ({
    signal,
    name: platform === 'REACT' && signal === 'REQUESTS' ? 'Page loads and requests' : SIGNAL_WORDS[signal],
  }))

const PLATFORM_WORDS: Record<Platform, string> = { REACT: 'react', SPRING_BOOT: 'spring-boot', FASTAPI: 'fastapi' }

/** The command that a developer runs in the folder of the app. */
export const setupCommand = (platform: Platform, server: string, key: string, live: boolean) =>
  `curl -fsSL ${server}/connect.sh | bash -s -- ${server} ${PLATFORM_WORDS[platform]} ${key}${live && platform !== 'REACT' ? ' --live' : ''}`
