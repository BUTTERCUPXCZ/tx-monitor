import { useQuery } from '@tanstack/react-query'
import { AlertTriangle } from '@untitledui/icons'
import { Card } from '@/components/app/Card'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Total, Totals } from '@/components/app/Totals'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import { describePart, fileSize, isNearlyFull, type Storage, usedSpace } from '@/lib/storage'
import { AppStorageTable } from './AppStorageTable'

/** Sizes change slowly, and measuring them reads all row counts. */
const RELOAD_MS = 60_000

export function StoragePage() {
  const storage = useQuery({ queryKey: ['storage'], queryFn: api.storage, refetchInterval: RELOAD_MS })
  return (
    <>
      <PageHeader title="Storage" description="How much space the saved data takes. Old data is deleted by itself." />
      {storage.isPending && <Loading>Measuring the storage…</Loading>}
      {storage.isError && <ErrorNote error={storage.error} onRetry={() => void storage.refetch()} />}
      {storage.data && <Overview storage={storage.data} />}
    </>
  )
}

function Overview({ storage }: { storage: Storage }) {
  const { freeBytes, diskBytes, parts, apps, eventsPerIssue } = storage
  const used = usedSpace(parts)
  return (
    <>
      {isNearlyFull(storage) && (
        <p role="alert" className="flex items-start gap-3 rounded-xl bg-warning-primary px-4 py-3 text-sm text-warning-primary">
          <AlertTriangle aria-hidden className="size-5 shrink-0" />
          The disk is nearly full. When it is full, new data cannot be saved. Free some space on it, or turn off logs that you do not need.
        </p>
      )}
      <Totals>
        <Total name="Used by TX Monitor">{used.complete ? '' : 'At least '}{fileSize(used.bytes)}</Total>
        <Total name="Free on the disk">{freeBytes === null ? 'Unknown' : fileSize(freeBytes)}</Total>
        <Total name="Size of the disk">{diskBytes === null ? 'Unknown' : fileSize(diskBytes)}</Total>
      </Totals>
      <Card title="What takes the space" description="And how long it is kept">
        <Parts parts={parts} eventsPerIssue={eventsPerIssue} />
      </Card>
      {apps.length > 0 && <AppStorageTable apps={apps} />}
    </>
  )
}

function Parts({ parts, eventsPerIssue }: Pick<Storage, 'parts' | 'eventsPerIssue'>) {
  const most = Math.max(1, ...parts.map(({ bytes }) => bytes ?? 0))
  return (
    <ul className="divide-y divide-secondary border-t border-secondary">
      {parts.map((part) => {
        const { name, kept } = describePart(part, eventsPerIssue)
        return (
          <li key={part.kind} className="grid items-center gap-x-8 gap-y-2 px-5 py-3.5 @3xl:grid-cols-[minmax(0,1fr)_minmax(0,1fr)_9rem]">
            <div className="min-w-0">
              <p className="text-sm font-medium text-primary">{name}</p>
              <p className="text-sm text-tertiary">{kept}</p>
            </div>
            <div aria-hidden className="h-2 overflow-hidden rounded-full bg-tertiary">
              {!!part.bytes && <div className="h-full min-w-1 rounded-full" style={{ width: `${(part.bytes / most) * 100}%`, background: 'var(--chart-main)' }} />}
            </div>
            <div className="text-sm tabular-nums @3xl:text-right">
              <p className="font-medium text-primary">{part.bytes === null ? 'Not measured' : fileSize(part.bytes)}</p>
              {part.rows !== null && <p className="text-tertiary">{formatCount(part.rows)} saved</p>}
            </div>
          </li>
        )
      })}
    </ul>
  )
}
