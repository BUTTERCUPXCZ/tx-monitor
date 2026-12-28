import { logs } from '@opentelemetry/api'
import { startBrowserSdk } from '@opentelemetry/browser-sdk'
import { browserDetector } from '@opentelemetry/browser-sdk/browser-detector'
import { FailedRequests } from './failed-requests.ts'
import type { MonitorOptions } from './options.ts'
import { measurePageLoad } from './page-load.ts'
import { watchErrors, watchUser } from './page-events.ts'
import { safePath } from './privacy.ts'
import { Reporter } from './reporter.ts'
import { createRequestTracking } from './requests.ts'
import { Steps } from './steps.ts'

let reporter: Reporter | undefined

/** Without performance data, requests are followed only to link errors and not sent anywhere. */
const KEEP_TRACES_LOCAL = {
  onStart() {},
  onEnd() {},
  forceFlush: () => Promise.resolve(),
  shutdown: () => Promise.resolve(),
}

/** Starts monitoring. Call it once, before the app renders. Does nothing on a server. */
export function startMonitor(options: MonitorOptions): void {
  if (typeof window === 'undefined' || reporter) return
  if (!options.server || !options.projectKey) {
    console.warn('TX Monitor is off: the server address or the project key is missing')
    return
  }
  try {
    reporter = start(options)
  } catch (problem) {
    console.warn('TX Monitor could not start', problem)
  }
}

/** Sends an error that the app handled itself. */
export function captureError(error: unknown): void {
  reporter?.report(error)
}

/** Used by the error boundary, which also knows the React components. */
export function captureReactError(error: unknown, components: string): void {
  reporter?.report(error, components)
}

function start(options: MonitorOptions): Reporter | undefined {
  const { app, version, environment, projectKey, backends = [], performance = true, privacy = {} } = options
  const server = options.server.replace(/\/+$/, '')
  const steps = new Steps()
  const failedRequests = new FailedRequests()
  const requests = createRequestTracking({ server, backends, steps: privacy.recordSteps === false ? new Steps() : steps, failedRequests })
  const headers = { 'x-tx-monitor-key': projectKey }
  const sdk = startBrowserSdk({
    logLevel: 'ERROR',
    serviceName: app,
    serviceVersion: version,
    resourceAttributes: environment ? { 'deployment.environment.name': environment } : {},
    resourceDetectors: [browserDetector],
    logs: { exportConfig: { url: `${server}/v1/logs`, headers }, batchProcessorConfig: { scheduledDelayMillis: 1_000 } },
    traces: performance ? { exportConfig: { url: `${server}/v1/traces`, headers }, batchProcessorConfig: { scheduledDelayMillis: 2_000 } } : { processors: [KEEP_TRACES_LOCAL] },
    instrumentations: requests.instrumentations,
  })
  if (sdk.invalidConfig) {
    console.warn('TX Monitor is off: the server address is not valid')
    return undefined
  }
  requests.watchFetch()
  if (performance) measurePageLoad()
  const created = new Reporter({
    logger: logs.getLogger('@tx-monitor/react'),
    steps,
    failedRequests,
    privacy,
    page: () => safePath(location.href, location.href),
  })
  watchErrors(created)
  watchUser(steps, failedRequests, privacy)
  return created
}
