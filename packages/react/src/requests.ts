import type { Span } from '@opentelemetry/api'
import { FetchInstrumentation } from '@opentelemetry/browser-instrumentation/experimental/fetch'
import { XhrInstrumentation } from '@opentelemetry/browser-instrumentation/experimental/xhr'
import type { FailedRequests } from './failed-requests.ts'
import { addressPattern, safePath, safeUrl } from './privacy.ts'
import type { Steps } from './steps.ts'

const isFailed = (status: number) => status === 0 || status >= 400

interface Settings {
  server: string
  backends: (string | RegExp)[]
  steps: Steps
  failedRequests: FailedRequests
}

/** Follows fetch and XMLHttpRequest (used by axios), and remembers which requests failed. */
export function createRequestTracking({ server, backends, steps, failedRequests }: Settings) {
  let started: Span | undefined
  const shared = {
    sanitizeUrl: (url: string) => safeUrl(url, location.href),
    ignoreUrls: [addressPattern(server)],
    propagateTraceHeaderCorsUrls: backends.map((backend) => (typeof backend === 'string' ? addressPattern(backend) : backend)),
  }
  const note = (method: string, url: string, result: string) => steps.add('request', `${method.toUpperCase()} ${safePath(url, location.href)} ${result}`.trim())

  const fetchTracking = new FetchInstrumentation({ ...shared, requestHook: (span) => { started = span } })
  const xhrTracking = new XhrInstrumentation({
    ...shared,
    applyCustomAttributesOnSpan: (span, xhr) => {
      if (isFailed(xhr.status)) failedRequests.add(span.spanContext(), xhr)
      // The browser does not tell the method, and gives no address when the request failed.
      note('', xhr.responseURL || location.origin, xhr.status === 0 ? 'failed' : String(xhr.status))
    },
  })

  /**
   * Must run after OpenTelemetry has replaced fetch. Its own hook runs only after the whole response
   * is read, which is later than most apps throw, so the result is noted here first.
   */
  function watchFetch(): void {
    const traced = globalThis.fetch
    globalThis.fetch = (input, init) => {
      started = undefined
      const response = traced(input, init)
      const span = started as Span | undefined
      started = undefined
      if (!span) return response
      const method = init?.method ?? (input instanceof Request ? input.method : 'GET')
      const url = input instanceof Request ? input.url : String(input)
      return response.then(
        (result) => {
          if (isFailed(result.status) && result.type !== 'opaque') failedRequests.add(span.spanContext(), result)
          note(method, url, String(result.status))
          return result
        },
        (error: unknown) => {
          const cancelled = error instanceof DOMException && error.name === 'AbortError'
          if (!cancelled) failedRequests.add(span.spanContext(), error)
          note(method, url, cancelled ? 'cancelled' : 'failed')
          throw error
        },
      )
    }
  }

  return { instrumentations: [fetchTracking, xhrTracking], watchFetch }
}
