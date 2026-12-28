import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { FormDialog } from '@/components/app/FormDialog'
import { ErrorNote } from '@/components/app/Notice'
import { Badge } from '@/components/base/badges/badges'
import { Button } from '@/components/base/buttons/button'
import { TimeChart } from '@/features/performance/TimeChart'
import { api } from '@/lib/api'
import { duration, type Range } from '@/lib/performance'
import type { Uptime, UptimeCheck, UptimePoint } from '@/lib/types'
import { CheckDialog } from './CheckDialog'
import { UptimeStrip } from './UptimeStrip'

const SERIES = [{ name: 'to answer', color: 'var(--chart-main)', value: (point: UptimePoint) => point.typicalMs }]

export function CheckCard({ uptime: { check, points }, range }: { uptime: Uptime; range: Range }) {
  const [showTimes, setShowTimes] = useState(false)
  const [dialog, setDialog] = useState<'change' | 'delete' | null>(null)
  const client = useQueryClient()
  const refresh = () => client.invalidateQueries()
  const toggle = useMutation({ mutationFn: () => api.updateCheck({ ...check, active: !check.active }), onSuccess: refresh })
  const remove = useMutation({ mutationFn: () => api.deleteCheck(check.id), onSuccess: refresh })
  const [first, second] = points
  const stepMs = first && second ? Date.parse(second.time) - Date.parse(first.time) : 0
  return (
    <Card
      title={check.name}
      description={<span className="[overflow-wrap:anywhere]">{check.projectName} · {check.url}</span>}
      actions={<State check={check} />}
    >
      <div className="flex flex-col gap-3 px-5 pb-4">
        {check.active && check.up === false && <p className="text-sm text-error-primary">{check.problem}</p>}
        <UptimeStrip name={check.name} points={points} range={range} stepMs={stepMs} />
        {toggle.error && <ErrorNote error={toggle.error} />}
        <div className="-ml-3 flex flex-wrap items-center gap-1">
          <Button color="tertiary" onPress={() => setShowTimes(!showTimes)}>{showTimes ? 'Hide answer times' : 'Show answer times'}</Button>
          <Button color="tertiary" onPress={() => setDialog('change')}>Change</Button>
          <Button color="tertiary" isDisabled={toggle.isPending} onPress={() => toggle.mutate()}>{check.active ? 'Turn off' : 'Turn on'}</Button>
          <Button color="tertiary" onPress={() => setDialog('delete')}>Delete</Button>
        </div>
      </div>
      {showTimes && (
        <TimeChart
          label={`Answer times of ${check.name}`}
          points={points}
          series={SERIES}
          isEmpty={(point) => point.typicalMs === null}
          emptyText="No answer"
          shape="line"
          format={duration}
          range={range}
          stepMs={stepMs}
          atLeast={10}
        />
      )}
      {dialog === 'change' && <CheckDialog projects={[]} check={check} onClose={() => setDialog(null)} />}
      {dialog === 'delete' && (
        <FormDialog
          title={`Delete ${check.name}?`}
          description="Its history and its alert are deleted too."
          submitLabel="Delete check"
          destructive
          canSubmit
          pending={remove.isPending}
          error={remove.error}
          onSubmit={() => remove.mutate()}
          onClose={() => setDialog(null)}
        />
      )}
    </Card>
  )
}

function State({ check }: { check: UptimeCheck }) {
  if (!check.active) return <Badge color="gray" size="md">Off</Badge>
  if (check.up === null) return <Badge color="gray" size="md">Checking soon</Badge>
  return check.up ? <Badge color="success" size="md">Up</Badge> : <Badge color="error" size="md">Down</Badge>
}
