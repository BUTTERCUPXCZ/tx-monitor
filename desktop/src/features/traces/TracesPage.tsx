import { keepPreviousData, useInfiniteQuery, useQuery } from '@tanstack/react-query'
import { Dataflow03 } from '@untitledui/icons'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { useDebounced } from '@/hooks/use-debounced'
import { api } from '@/lib/api'
import { RELOAD_MS } from '@/lib/reload'
import { isTracesNarrowed, type TraceFilters, traceQuery, TRACES_PER_LOAD } from '@/lib/trace-query'
import { cx } from '@/utils/cx'
import { TraceFilterBar } from './TraceFilterBar'
import { TraceTable } from './TraceTable'

interface Props {
  filters: TraceFilters
  onFiltersChange: (filters: TraceFilters) => void
}

export function TracesPage({ filters, onFiltersChange }: Props) {
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const search = useDebounced(filters.search)
  const asked = { ...filters, search }
  const traces = useInfiniteQuery({
    queryKey: ['performance', 'traces', asked],
    queryFn: ({ pageParam }) => api.traces(traceQuery(asked, pageParam)),
    initialPageParam: 0,
    getNextPageParam: (page, pages) => (page.length === TRACES_PER_LOAD ? pages.length * TRACES_PER_LOAD : undefined),
    // While older requests are open, new ones would push the list away under the reader.
    refetchInterval: (query) => ((query.state.data?.pages.length ?? 0) > 1 ? false : RELOAD_MS),
    placeholderData: keepPreviousData,
  })
  // New requests move the others down, so the next load can start with some that are already shown.
  const found = [...new Map(traces.data?.pages.flat().map((trace) => [`${trace.traceId}${trace.startedAt}`, trace])).values()]
  return (
    <>
      <PageHeader title="Traces" description="Every request, through all apps that took part. Open one to see each step." />
      <TraceFilterBar filters={filters} projects={projects.data ?? []} onChange={onFiltersChange} />
      {traces.isError && <ErrorNote error={traces.error} onRetry={() => void traces.refetch()} />}
      {traces.isPending && <Loading>Loading requests…</Loading>}
      {traces.isSuccess && found.length === 0 && (
        <EmptyNote icon={Dataflow03} title="No requests found">
          {isTracesNarrowed(filters) ? 'Try another text, time or period.' : 'Use the app and wait a few seconds. New requests appear by themselves.'}
        </EmptyNote>
      )}
      {found.length > 0 && (
        <div className={cx('rounded-xl bg-primary shadow-xs ring-1 ring-secondary', traces.isPlaceholderData && 'opacity-60')}>
          <TraceTable traces={found} />
          {traces.hasNextPage && (
            <div className="flex justify-center border-t border-secondary p-3">
              <Button color="secondary" isLoading={traces.isFetchingNextPage} onPress={() => void traces.fetchNextPage()}>Load more</Button>
            </div>
          )}
        </div>
      )}
    </>
  )
}
