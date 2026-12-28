import { keepPreviousData, useInfiniteQuery, useQuery } from '@tanstack/react-query'
import { File06 } from '@untitledui/icons'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { useDebounced } from '@/hooks/use-debounced'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { isLogsNarrowed, type LogFilters, logQuery, LOGS_PER_LOAD } from '@/lib/log-query'
import { RELOAD_MS } from '@/lib/reload'
import type { Log, Project } from '@/lib/types'
import { cx } from '@/utils/cx'
import { LogFilterBar } from './LogFilterBar'
import { LogList } from './LogList'

interface Props {
  filters: LogFilters
  onFiltersChange: (filters: LogFilters) => void
}

export function LogsPage({ filters, onFiltersChange }: Props) {
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const search = useDebounced(filters.search)
  const asked = { ...filters, search }
  const logs = useInfiniteQuery({
    queryKey: ['logs', asked],
    queryFn: ({ pageParam }) => api.logs(logQuery(asked, pageParam)),
    initialPageParam: undefined as Log | undefined,
    getNextPageParam: (page) => (page.length === LOGS_PER_LOAD ? page.at(-1) : undefined),
    // While older logs are open, new ones would push the list away under the reader.
    refetchInterval: (query) => ((query.state.data?.pages.length ?? 0) > 1 ? false : RELOAD_MS),
    placeholderData: keepPreviousData,
  })
  const found = logs.data?.pages.flat() ?? []
  return (
    <>
      <PageHeader title="Logs" description="What your apps wrote, newest first. Select a line to read all of it." />
      <LogFilterBar filters={filters} projects={projects.data ?? []} onChange={onFiltersChange} />
      {logs.isError && <ErrorNote error={logs.error} onRetry={() => void logs.refetch()} />}
      {logs.isPending && <Loading>Loading logs…</Loading>}
      {logs.isSuccess && found.length === 0 && (
        <div className="rounded-xl bg-primary shadow-xs ring-1 ring-secondary">
          <NoLogs filters={filters} projects={projects.data ?? []} />
        </div>
      )}
      {found.length > 0 && (
        <div className={cx('rounded-xl bg-primary pt-2 shadow-xs ring-1 ring-secondary', logs.isPlaceholderData && 'opacity-60')}>
          <LogList logs={found} />
          {logs.hasNextPage && (
            <div className="flex justify-center px-4 pb-4">
              <Button color="secondary" isLoading={logs.isFetchingNextPage} onPress={() => void logs.fetchNextPage()}>Load older logs</Button>
            </div>
          )}
        </div>
      )}
    </>
  )
}

/** Says why the list is empty: logs are off, or nothing matches. */
function NoLogs({ filters, projects }: { filters: LogFilters; projects: Project[] }) {
  const chosen = projects.filter(({ id }) => !filters.projectId || String(id) === filters.projectId)
  if (chosen.length > 0 && chosen.every((project) => !project.storeLogs)) {
    const open = () => navigate({ view: 'projects', id: chosen[0]?.id })
    return (
      <EmptyNote icon={File06} title="Logs are off" action={<Button onPress={open}>Go to projects</Button>}>
        Logs can hold private text, so you choose which apps save them. Open a project, then Settings, and turn on “Save logs”.
      </EmptyNote>
    )
  }
  return (
    <EmptyNote icon={File06} title="No logs found">
      {isLogsNarrowed(filters) ? 'Try another text, level or period.' : 'Use the app and wait a few seconds. New logs appear by themselves.'}
    </EmptyNote>
  )
}
