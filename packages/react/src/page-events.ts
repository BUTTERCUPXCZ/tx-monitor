import type { FailedRequests } from './failed-requests.ts'
import type { PrivacyOptions } from './options.ts'
import { safePath } from './privacy.ts'
import type { Reporter } from './reporter.ts'
import type { Steps } from './steps.ts'

const CLICKABLE = 'button, a, input, select, textarea, summary, [role="button"], [role="menuitem"], [role="tab"], [role="option"]'

export function watchErrors(reporter: Reporter): void {
  window.addEventListener('error', (event) => reporter.report(event.error ?? event.message))
  window.addEventListener('unhandledrejection', (event) => reporter.report(event.reason))
}

export function watchUser(steps: Steps, failedRequests: FailedRequests, privacy: PrivacyOptions): void {
  const record = privacy.recordSteps !== false
  window.addEventListener('click', (event) => {
    failedRequests.forgetRecent()
    const element = event.target instanceof Element ? event.target.closest(CLICKABLE) : null
    if (record && element) steps.add('click', describeElement(element, privacy.recordClickText === true))
  }, { capture: true })
  if (record) watchPages(steps)
}

/** Typed values are never read. Text is read only when the app allows it. */
function describeElement(element: Element, withText: boolean): string {
  const kind = element.getAttribute('role') ?? (element.localName === 'a' ? 'link' : element.localName)
  const text = withText && !element.matches('input, select, textarea') ? element.textContent.trim() : ''
  if (text) return `${kind} "${text.slice(0, 60)}"`
  const name = element.getAttribute('data-testid') ?? element.getAttribute('name') ?? element.id
  return /^[A-Za-z][\w-]*$/.test(name) ? `${kind} ${name}` : kind
}

function watchPages(steps: Steps): void {
  let current = ''
  const note = () => {
    const path = safePath(location.href, location.href)
    if (path !== current) steps.add('page', path)
    current = path
  }
  note()
  for (const name of ['pushState', 'replaceState'] as const) {
    const original = history[name]
    history[name] = function (...args) {
      original.apply(this, args)
      note()
    }
  }
  window.addEventListener('popstate', note)
}
