import { duration, percent, share } from './performance'
import type { UptimePoint } from './types'

/** Round down, so that "100%" always means no failure. */
const upShare = (count: number, failed: number) => Math.floor(share(count - failed, count) * 100) / 100

export function uptimeText(points: UptimePoint[], period: string): string {
  const count = points.reduce((sum, point) => sum + point.count, 0)
  const failed = points.reduce((sum, point) => sum + point.failed, 0)
  if (count === 0) return `Not checked in the ${period}`
  const up = upShare(count, failed)
  return `${up > 10 ? `${up}%` : percent(up)} up in the ${period}`
}

export function pointText({ count, failed, typicalMs }: UptimePoint): string {
  if (count === 0) return 'Not checked'
  const speed = typicalMs === null ? '' : `, answered in ${duration(typicalMs)}`
  if (failed === 0) return `Up${speed}`
  return failed === count ? 'Down' : `${failed} of ${count} checks failed${speed}`
}

/** A quick check while typing. The server checks again. */
export function isWebAddress(text: string): boolean {
  try {
    const { protocol, username, password } = new URL(text)
    return (protocol === 'http:' || protocol === 'https:') && username === '' && password === ''
  } catch {
    return false
  }
}
