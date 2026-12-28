export type Signal = 'ERRORS' | 'REQUESTS' | 'LOGS' | 'METRICS'

/** When a kind of data last arrived. */
export interface Arrival {
  signal: Signal
  lastAt: string
}
