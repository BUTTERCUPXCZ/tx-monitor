import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Activity, Plus } from '@untitledui/icons'
import { useState } from 'react'
import { Choice } from '@/components/app/Choice'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { api } from '@/lib/api'
import type { Range } from '@/lib/performance'
import { RELOAD_MS } from '@/lib/reload'
import { CheckCard } from './CheckCard'
import { CheckDialog } from './CheckDialog'

interface Props {
  range: Range
  onRangeChange: (range: Range) => void
}

export default function UptimePage({ range, onRangeChange }: Props) {
  const [creating, setCreating] = useState(false)
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const uptime = useQuery({ queryKey: ['uptime', range], queryFn: () => api.uptime(range), refetchInterval: RELOAD_MS, placeholderData: keepPreviousData })
  const error = uptime.error ?? projects.error
  const add = <Button iconLeading={Plus} isDisabled={!projects.data?.length} onPress={() => setCreating(true)}>New check</Button>
  return (
    <>
      <PageHeader title="Uptime" description="Checks every minute whether your apps answer, and notifies you when one is down" actions={!!uptime.data?.length && add} />
      {error && <ErrorNote error={error} onRetry={() => void Promise.all([uptime.refetch(), projects.refetch()])} />}
      {uptime.isPending && <Loading>Loading checks…</Loading>}
      {uptime.data?.length === 0 && (
        <EmptyNote icon={Activity} title="No checks yet" action={add}>
          Add the address of an app. TX Monitor asks it for an answer every minute and tells you when it stops answering.
        </EmptyNote>
      )}
      {!!uptime.data?.length && (
        <>
          <Choice<Range>
            label="Period"
            value={range}
            choices={{ HOUR: '1 hour', DAY: '24 hours', WEEK: '7 days', MONTH: '30 days' }}
            onChange={onRangeChange}
          />
          <div className="grid items-start gap-4 @7xl:grid-cols-2">
            {uptime.data.map((item) => <CheckCard key={item.check.id} uptime={item} range={range} />)}
          </div>
        </>
      )}
      {creating && projects.data && <CheckDialog projects={projects.data} onClose={() => setCreating(false)} />}
    </>
  )
}
