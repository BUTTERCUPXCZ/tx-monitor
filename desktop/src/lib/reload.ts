import type { Range } from './performance'

/** Graphs and logs reload on a timer, because their data arrives all the time. */
export const RELOAD_MS = 15_000

const LIVE_MS = 2_000

/** Live graphs move with every step of two seconds. */
export const reloadMs = (range: Range) => (range === 'LIVE' ? LIVE_MS : RELOAD_MS)
