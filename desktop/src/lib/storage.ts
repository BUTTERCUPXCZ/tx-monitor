export type StorageKind = 'ERRORS' | 'REQUESTS' | 'LOGS' | 'METRICS' | 'MESSAGES' | 'OTHER'

/** One kind of data. Null bytes could not be measured now; other nulls say nothing for this kind. */
export interface StoragePart {
  kind: StorageKind
  bytes: number | null
  rows: number | null
  days: number | null
}

/** What one app saved. The bytes are an estimate from its share of the rows. */
export interface AppStorage {
  projectId: number
  name: string
  bytes: number
  errors: number
  requests: number | null
  logs: number | null
  metrics: number | null
}

export interface Storage {
  freeBytes: number | null
  diskBytes: number | null
  /** How many copies of one error are kept. */
  eventsPerIssue: number
  parts: StoragePart[]
  apps: AppStorage[]
}

const UNITS = ['KB', 'MB', 'GB', 'TB']

/** Sizes as people read them on a disk, where 1 MB is a million bytes. */
export function fileSize(bytes: number): string {
  if (bytes === 0) return 'Nothing'
  let value = bytes / 1_000
  let unit = 0
  while (value >= 999.5 && unit < UNITS.length - 1) {
    value /= 1_000
    unit += 1
  }
  if (value < 1 && unit === 0) return 'Less than 1 KB'
  return `${value.toLocaleString('en', { maximumFractionDigits: value < 10 ? 1 : 0 })} ${UNITS[unit]}`
}

export function describePart({ kind, days }: StoragePart, eventsPerIssue: number): { name: string; kept: string } {
  switch (kind) {
    case 'ERRORS':
      return { name: 'Errors', kept: `The newest ${eventsPerIssue.toLocaleString('en')} copies of each error, for ${days} days` }
    case 'REQUESTS':
      return { name: 'Requests and page loads', kept: `${days} days` }
    case 'LOGS':
      return { name: 'Logs', kept: `${days} days` }
    case 'METRICS':
      return { name: 'Memory, CPU and other measurements', kept: `${days} days` }
    case 'MESSAGES':
      return { name: 'Waiting line', kept: 'New data passes through here. Up to 14 days, then it is deleted by itself' }
    case 'OTHER':
      return { name: 'Everything else', kept: 'Issues, accounts, dashboards, alerts and uptime results' }
  }
}

/** Everything that was measured, and whether something is missing in it. */
export function usedSpace(parts: StoragePart[]): { bytes: number; complete: boolean } {
  return { bytes: parts.reduce((sum, { bytes }) => sum + (bytes ?? 0), 0), complete: parts.every(({ bytes }) => bytes !== null) }
}

/** Below a tenth of the disk, or 5 GB, it is time to act. */
export const isNearlyFull = ({ freeBytes, diskBytes }: Pick<Storage, 'freeBytes' | 'diskBytes'>) =>
  freeBytes !== null && diskBytes !== null && (freeBytes < diskBytes / 10 || freeBytes < 5e9)
