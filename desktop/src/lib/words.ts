import { shortType } from './format'
import type { IssueStatus, Platform, StackFrame } from './types'

/** The words for each status, the same everywhere in the app. */
export const STATUS_WORDS: Record<IssueStatus, { name: string; action: string; done: string; help: string }> = {
  OPEN: { name: 'Open', action: 'Reopen', done: 'opened again', help: 'Move this back to the open issues' },
  RESOLVED: { name: 'Fixed', action: 'Mark as fixed', done: 'marked as fixed', help: 'Use this after you fix the code. It opens again if the error returns' },
  IGNORED: { name: 'Ignored', action: 'Ignore', done: 'ignored', help: 'Hide this and stop notifications about it' },
}

export const sideOf = (platform: Platform) => (platform === 'REACT' ? 'Frontend' : 'Backend')

const COMMON_DETAILS: Record<string, string> = {
  'http.request.method': 'Request type',
  'http.response.status_code': 'Response status',
  'http.route': 'Endpoint',
  'url.path': 'Address',
  'user_agent.original': 'Browser',
  'txmonitor.components': 'React components',
}

const STEPS = 'txmonitor.steps'
const STEP_WORDS: Record<string, string> = { click: 'Clicked', page: 'Opened the page', request: 'Sent a request' }

export interface Step {
  time: string
  action: string
  text: string
}

/** What the user did before the error, oldest first. Our React package sends one line per step. */
export function readSteps(attributes: Record<string, string>): Step[] {
  return (attributes[STEPS] ?? '').split('\n').flatMap((line) => {
    const [time = '', kind = '', ...text] = line.split(' ')
    const action = STEP_WORDS[kind]
    return action && !Number.isNaN(Date.parse(time)) ? [{ time, action, text: text.join(' ') }] : []
  })
}

/** Splits the details of an error into those most people need and the technical rest. */
export function splitDetails(attributes: Record<string, string>) {
  const common: [string, string][] = []
  const technical: [string, string][] = []
  for (const [name, value] of Object.entries(attributes).sort(([a], [b]) => a.localeCompare(b))) {
    if (name === STEPS) continue
    const label = COMMON_DETAILS[name]
    if (!label) technical.push([name, value])
    else if (!(name === 'url.path' && attributes['http.route'] === value)) common.push([label, value])
  }
  return { common, technical }
}

export function describePlace(frame: StackFrame): string {
  const line = frame.line === null ? '' : `, line ${frame.line}`
  return `${frame.file}${line}`
}

/** A message of one word, such as a missing key, says too little without its error type. */
export function readableTitle(message: string, type: string | null): string {
  if (!type || message.trim().includes(' ')) return message
  const name = shortType(type)
  return message === type || message === name ? name : `${name}: ${message}`
}
