export type StepKind = 'click' | 'page' | 'request'

const MAX_STEPS = 20
const MAX_TEXT = 120

/** Remembers the last things that happened, one line each: time, kind and text. */
export class Steps {
  #lines: string[] = []
  readonly #now: () => Date

  constructor(now: () => Date = () => new Date()) {
    this.#now = now
  }

  add(kind: StepKind, text: string): void {
    const line = text.replace(/\s+/g, ' ').trim().slice(0, MAX_TEXT)
    this.#lines.push(`${this.#now().toISOString()} ${kind} ${line}`)
    if (this.#lines.length > MAX_STEPS) this.#lines.shift()
  }

  list(): string[] {
    return [...this.#lines]
  }
}
