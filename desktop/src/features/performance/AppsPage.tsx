import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Folder, SearchLg } from '@untitledui/icons'
import { useState } from 'react'
import { Choice } from '@/components/app/Choice'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { Input } from '@/components/base/input/input'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { PERFORMANCE_RANGES, type Range } from '@/lib/performance'
import { RELOAD_MS } from '@/lib/reload'
import { cx } from '@/utils/cx'
import { AppsTable } from './AppsTable'

interface Props {
  range: Range
  onRangeChange: (range: Range) => void
}

/** Every app in one table, like the services page of SigNoz. */
export default function AppsPage({ range, onRangeChange }: Props) {
  const [search, setSearch] = useState('')
  const apps = useQuery({
    queryKey: ['performance', 'apps', range],
    queryFn: () => api.apps(range),
    refetchInterval: RELOAD_MS,
    placeholderData: keepPreviousData,
  })
  const wanted = search.trim().toLowerCase()
  const found = apps.data?.filter(({ name }) => name.toLowerCase().includes(wanted)) ?? []
  return (
    <>
      <PageHeader title="Performance" description="How fast your apps are, how busy they are, and how often they fail. Select an app to see its graphs." />
      <div className="flex flex-wrap items-center gap-3">
        <div className="min-w-60 flex-1">
          <Input type="search" icon={SearchLg} aria-label="Search apps" placeholder="Name of the app" maxLength={100} value={search} onChange={(event) => setSearch(event.target.value)} className="text-sm" />
        </div>
        <Choice<Range> label="Period" value={range} choices={PERFORMANCE_RANGES} onChange={onRangeChange} />
      </div>
      {apps.isError && <ErrorNote error={apps.error} onRetry={() => void apps.refetch()} />}
      {apps.isPending && <Loading>Loading your apps…</Loading>}
      {apps.data?.length === 0 && (
        <EmptyNote icon={Folder} title="No projects yet" action={<Button onPress={() => navigate({ view: 'projects' })}>Go to projects</Button>}>
          Create a project and connect your app. It then appears here.
        </EmptyNote>
      )}
      {!!apps.data?.length && found.length === 0 && <EmptyNote icon={SearchLg} title="No apps found">Try another name.</EmptyNote>}
      {found.length > 0 && (
        <div className={cx('rounded-xl bg-primary shadow-xs ring-1 ring-secondary', apps.isPlaceholderData && 'opacity-60')}>
          <AppsTable apps={found} />
        </div>
      )}
    </>
  )
}
