import { type Context, type Logger, ROOT_CONTEXT, SeverityNumber, trace } from '@opentelemetry/api'
import type { FailedRequests } from './failed-requests.ts'
import type { OutgoingError, PrivacyOptions } from './options.ts'
import { matches } from './privacy.ts'
import type { Steps } from './steps.ts'

/** Stops an endless error loop from flooding the server. */
const MAX_PER_MINUTE = 30
const MINUTE = 60_000

interface Parts {
  logger: Pick<Logger, 'emit'>
  steps: Steps
  failedRequests: FailedRequests
  privacy: PrivacyOptions
  page: () => string
  now?: () => number
}

/** Turns anything that was thrown into one error record and sends it once. */
export class Reporter {
  readonly #parts: Parts
  readonly #seen = new WeakSet<object>()
  #sentAt: number[] = []

  constructor(parts: Parts) {
    this.#parts = parts
  }

  report(thrown: unknown, components?: string): void {
    try {
      this.#report(thrown, components)
    } catch (problem) {
      // Monitoring must never break the app it watches.
      console.warn('TX Monitor could not send an error', problem)
    }
  }

  #report(thrown: unknown, components?: string): void {
    if (thrown === null || thrown === undefined) return
    if (typeof thrown === 'object') {
      if (this.#seen.has(thrown)) return
      this.#seen.add(thrown)
    }
    const { logger, steps, privacy, page } = this.#parts
    const found: OutgoingError = { ...describe(thrown), page: page(), steps: steps.list() }
    if (matches(found.message, privacy.ignoreErrors ?? [])) return
    const error = privacy.beforeSend ? privacy.beforeSend(found) : found
    if (!error || !this.#underLimit()) return
    logger.emit({
      eventName: 'exception',
      severityNumber: SeverityNumber.ERROR,
      context: this.#contextFor(thrown),
      attributes: {
        'exception.message': error.message,
        ...(error.type && { 'exception.type': error.type }),
        ...(error.stacktrace && { 'exception.stacktrace': error.stacktrace }),
        ...(error.steps.length > 0 && { 'txmonitor.steps': error.steps.join('\n') }),
        ...(components && { 'txmonitor.components': components }),
        'url.path': error.page,
      },
    })
  }

  #contextFor(thrown: unknown): Context {
    const request = this.#parts.failedRequests.findFor(thrown)
    return request ? trace.setSpanContext(ROOT_CONTEXT, request) : ROOT_CONTEXT
  }

  #underLimit(): boolean {
    const now = (this.#parts.now ?? Date.now)()
    this.#sentAt = this.#sentAt.filter((time) => time > now - MINUTE)
    if (this.#sentAt.length >= MAX_PER_MINUTE) return false
    this.#sentAt.push(now)
    return true
  }
}

function describe(thrown: unknown): Pick<OutgoingError, 'type' | 'message' | 'stacktrace'> {
  if (typeof thrown === 'object' && thrown !== null && 'message' in thrown && typeof thrown.message === 'string') {
    const { name, stack } = thrown as Partial<Error>
    return {
      message: thrown.message,
      type: typeof name === 'string' ? name : undefined,
      stacktrace: typeof stack === 'string' ? stack : undefined,
    }
  }
  // The content of other objects is not sent, because it can hold private data.
  return { message: typeof thrown === 'object' ? 'An object that is not an error was thrown' : String(thrown) }
}
