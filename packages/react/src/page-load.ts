import { ROOT_CONTEXT, trace } from '@opentelemetry/api'
import { safePath } from './privacy.ts'

/** Measures how long the page took to load, from the click on its link until it is complete. */
export function measurePageLoad(tracer = trace.getTracer('@tx-monitor/react')): void {
  // The browser fills in the end time only after the load event is over.
  const later = () => setTimeout(() => send(tracer), 0)
  if (document.readyState === 'complete') later()
  else window.addEventListener('load', later, { once: true })
}

function send(tracer: ReturnType<typeof trace.getTracer>): void {
  const [entry] = performance.getEntriesByType('navigation')
  const end = (entry as PerformanceNavigationTiming | undefined)?.loadEventEnd ?? 0
  if (end <= 0) return
  const attributes = { 'txmonitor.page': true, 'url.path': safePath(location.href, location.href) }
  const span = tracer.startSpan('page load', { startTime: new Date(performance.timeOrigin), attributes }, ROOT_CONTEXT)
  span.end(new Date(performance.timeOrigin + end))
}
