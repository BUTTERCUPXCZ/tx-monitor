import { keepPreviousData, useQueries, useQuery } from '@tanstack/react-query'
import { CheckCircle, SearchLg } from '@untitledui/icons'
import { useState } from 'react'
import type { Selection } from 'react-aria-components'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Tab, TabList, TabPanel, Tabs } from '@/components/application/tabs/tabs'
import { TableCard } from '@/components/application/table/table'
import { Button } from '@/components/base/buttons/button'
import { useDebounced } from '@/hooks/use-debounced'
import { navigate } from '@/hooks/use-route'
import { type StatusChange, useSetStatus } from '@/hooks/use-set-status'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import { type IssueFilters, isNarrowed, PAGE_SIZE } from '@/lib/issue-query'
import type { IssueStatus } from '@/lib/types'
import { STATUS_WORDS } from '@/lib/words'
import { IssueFilterBar } from './IssueFilterBar'
import { IssueTable } from './IssueTable'
import { StatusActions } from './StatusActions'

const TABS: { id: IssueFilters['status']; label: string }[] = [
  { id: 'OPEN', label: STATUS_WORDS.OPEN.name },
  { id: 'RESOLVED', label: STATUS_WORDS.RESOLVED.name },
  { id: 'IGNORED', label: STATUS_WORDS.IGNORED.name },
  { id: 'ALL', label: 'All' },
]

interface Props {
  filters: IssueFilters
  onFiltersChange: (filters: IssueFilters) => void
}

export function IssuesPage({ filters, onFiltersChange }: Props) {
  const [selected, setSelected] = useState<Selection>(new Set())
  const [undo, setUndo] = useState<{ done: StatusChange; back: IssueStatus } | null>(null)
  const settled = useDebounced(filters)
  const list = useQuery({ queryKey: ['issues', settled], queryFn: () => api.issues(settled), placeholderData: keepPreviousData })
  const counts = useQueries({
    queries: TABS.map((tab) => {
      const query = { ...settled, status: tab.id, page: 0 }
      return { queryKey: ['issues', 'count', query], queryFn: () => api.countIssues(query), placeholderData: keepPreviousData }
    }),
  })
  const setStatus = useSetStatus()

  const issues = list.data?.items ?? []
  const total = list.data?.total ?? 0
  const chosen = issues.filter((issue) => selected === 'all' || selected.has(issue.id)).map((issue) => issue.id)

  const change = (next: IssueFilters) => {
    setSelected(new Set())
    onFiltersChange(next)
  }
  const apply = (ids: number[], status: IssueStatus, back: IssueFilters['status']) => {
    const done = { ids, status }
    setStatus.mutate(done, {
      onSuccess: () => {
        setSelected(new Set())
        setUndo(back === 'ALL' ? null : { done, back })
      },
    })
  }

  return (
    <>
      <PageHeader title="Issues" description="Problems found in your apps. Select one to see where it happened." />
      <IssueFilterBar filters={filters} onChange={change} />
      {setStatus.error && <ErrorNote error={setStatus.error} />}
      {list.isError && <ErrorNote error={list.error} onRetry={() => void list.refetch()} />}
      <Tabs selectedKey={filters.status} onSelectionChange={(key) => change({ ...filters, status: key as IssueFilters['status'], page: 0 })} className="gap-3">
        <div className="flex min-h-10 flex-wrap items-center justify-between gap-3">
          <TabList type="button-minimal" aria-label="Issue status" className="w-fit">
            {TABS.map((tab, index) => {
              const count = counts[index]?.data
              return <Tab key={tab.id} id={tab.id}>{tab.label}{count !== undefined && ` (${formatCount(count)})`}</Tab>
            })}
          </TabList>
          <div className="flex flex-wrap items-center gap-2">
            {chosen.length > 0 ? (
              <>
                <span className="text-sm text-tertiary">{chosen.length} selected</span>
                <StatusActions current={filters.status} isDisabled={setStatus.isPending} onChange={(status) => apply(chosen, status, filters.status)} />
              </>
            ) : (
              undo && (
                <p role="status" className="flex items-center gap-2 text-sm text-tertiary">
                  {undo.done.ids.length === 1 ? '1 issue' : `${undo.done.ids.length} issues`} {STATUS_WORDS[undo.done.status].done}
                  <Button
                    color="link-color"
                    isDisabled={setStatus.isPending}
                    onPress={() => setStatus.mutate({ ids: undo.done.ids, status: undo.back }, { onSuccess: () => setUndo(null) })}
                  >
                    Undo
                  </Button>
                </p>
              )
            )}
          </div>
        </div>
        <TabPanel id={filters.status}>
          <TableCard.Root size="sm">
            {list.isPending && <Loading>Loading issues…</Loading>}
            {list.isSuccess && total === 0 && <NoIssues filters={filters} />}
            {issues.length > 0 && <IssueTable issues={issues} showStatus={filters.status === 'ALL'} selected={selected} onSelect={setSelected} busy={setStatus.isPending} onSetStatus={(issue, status) => apply([issue.id], status, issue.status)} />}
          </TableCard.Root>
        </TabPanel>
      </Tabs>
      {(total > PAGE_SIZE || filters.page > 0) && <Pager page={filters.page} total={total} onChange={(page) => change({ ...filters, page })} />}
    </>
  )
}

function Pager({ page, total, onChange }: { page: number; total: number; onChange: (page: number) => void }) {
  const first = page * PAGE_SIZE + 1
  const last = Math.min(total, first + PAGE_SIZE - 1)
  return (
    <nav aria-label="Pages" className="flex items-center justify-between gap-3 text-sm text-tertiary">
      <span>{first > total ? 'No issues on this page' : `${formatCount(first)}–${formatCount(last)} of ${formatCount(total)}`}</span>
      <span className="flex gap-2">
        <Button color="secondary" isDisabled={page === 0} onPress={() => onChange(page - 1)}>Previous</Button>
        <Button color="secondary" isDisabled={last >= total} onPress={() => onChange(page + 1)}>Next</Button>
      </span>
    </nav>
  )
}

function NoIssues({ filters }: { filters: IssueFilters }) {
  if (isNarrowed(filters)) return <EmptyNote icon={SearchLg} title="No matching issues">Try other words or clear the filters.</EmptyNote>
  if (filters.status === 'RESOLVED' || filters.status === 'IGNORED') {
    return <EmptyNote icon={CheckCircle} title={`No ${STATUS_WORDS[filters.status].name.toLowerCase()} issues`}>Issues you mark this way appear here.</EmptyNote>
  }
  return (
    <EmptyNote icon={CheckCircle} title="Nothing to fix" action={<Button color="secondary" onPress={() => navigate({ view: 'projects' })}>Connect an app</Button>}>
      New errors appear here by themselves. You can connect another app at any time.
    </EmptyNote>
  )
}
