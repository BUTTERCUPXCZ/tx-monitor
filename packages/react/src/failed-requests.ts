import type { SpanContext } from '@opentelemetry/api'

/** An app usually throws right after a failed response, so a later error is not linked. */
const WINDOW_MS = 1_000
const MAX_CAUSES = 5

interface Failure {
  request: SpanContext
  at: number
}

const isObject = (value: unknown): value is Record<string, unknown> => typeof value === 'object' && value !== null

/**
 * Finds the failed request behind an error. Browsers do not connect the two, so an error thrown after
 * a failed request would otherwise not lead to the backend error that caused it.
 */
export class FailedRequests {
  /** Exact links: the error a request was rejected with, its response, or its XMLHttpRequest. */
  readonly #known = new WeakMap<object, SpanContext>()
  #recent: Failure[] = []
  readonly #now: () => number

  constructor(now: () => number = () => performance.now()) {
    this.#now = now
  }

  add(request: SpanContext, source: unknown): void {
    if (isObject(source)) this.#known.set(source, request)
    this.#recent = [...this.#stillRecent(), { request, at: this.#now() }]
  }

  /** A new user action starts something else, so earlier failures no longer explain an error. */
  forgetRecent(): void {
    this.#recent = []
  }

  findFor(error: unknown): SpanContext | undefined {
    return this.#findExact(error) ?? this.#findRecent()
  }

  #findExact(error: unknown): SpanContext | undefined {
    let current = error
    for (let depth = 0; depth < MAX_CAUSES && isObject(current); depth++) {
      for (const candidate of [current, current.response, current.request]) {
        const request = isObject(candidate) ? this.#known.get(candidate) : undefined
        if (request) return request
      }
      current = current.cause
    }
    return undefined
  }

  /** Two different failures at the same time are ambiguous. No link is better than a wrong one. */
  #findRecent(): SpanContext | undefined {
    const recent = this.#stillRecent()
    return recent.length === 1 ? recent[0]?.request : undefined
  }

  #stillRecent(): Failure[] {
    const oldest = this.#now() - WINDOW_MS
    return this.#recent.filter((failure) => failure.at >= oldest)
  }
}
