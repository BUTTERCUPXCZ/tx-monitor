import type { Platform } from './types'

const STEPS: [Intl.RelativeTimeFormatUnit, number][] = [
  ['day', 86_400],
  ['hour', 3_600],
  ['minute', 60],
]

const relative = new Intl.RelativeTimeFormat('en', { numeric: 'auto' })
const exact = new Intl.DateTimeFormat('en', { dateStyle: 'medium', timeStyle: 'medium' })
const number = new Intl.NumberFormat('en')

export const PLATFORM_NAMES: Record<Platform, string> = {
  REACT: 'React',
  SPRING_BOOT: 'Spring Boot',
  FASTAPI: 'FastAPI',
}

export function timeAgo(iso: string, now = Date.now()): string {
  const seconds = Math.round((now - Date.parse(iso)) / 1000)
  for (const [unit, size] of STEPS) {
    if (seconds >= size) return relative.format(-Math.floor(seconds / size), unit)
  }
  return 'just now'
}

/** Date and time in the computer's own time zone. */
export const fullTime = (iso: string) => exact.format(new Date(iso))

const precise = new Intl.DateTimeFormat('en', {
  month: 'short',
  day: 'numeric',
  hour: 'numeric',
  minute: '2-digit',
  second: '2-digit',
})

/** Short, but with seconds, to compare lines that are close together. */
export const exactTime = (iso: string) => precise.format(new Date(iso))

export const formatCount = (value: number) => number.format(value)

/** Java types are long; the last part is what a developer looks for. */
export const shortType = (type: string) => type.slice(type.lastIndexOf('.') + 1)
