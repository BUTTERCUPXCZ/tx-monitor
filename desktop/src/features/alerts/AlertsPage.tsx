import { useQuery } from '@tanstack/react-query'
import { Bell01, Plus } from '@untitledui/icons'
import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { api } from '@/lib/api'
import { AlertHistory } from './AlertHistory'
import { RuleDialog } from './RuleDialog'
import { RuleList } from './RuleList'

export function AlertsPage() {
  const [creating, setCreating] = useState(false)
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const rules = useQuery({ queryKey: ['alert-rules'], queryFn: api.alertRules })
  const alerts = useQuery({ queryKey: ['alerts'], queryFn: api.alerts })
  const error = rules.error ?? alerts.error ?? projects.error
  const add = <Button iconLeading={Plus} isDisabled={!projects.data?.length} onPress={() => setCreating(true)}>New alert</Button>
  return (
    <>
      <PageHeader title="Alerts" description="Get a desktop notification when an app is slow, fails often or is down" actions={!!rules.data?.length && add} />
      {error && <ErrorNote error={error} onRetry={() => void Promise.all([rules.refetch(), alerts.refetch(), projects.refetch()])} />}
      {rules.isPending && <Loading>Loading alerts…</Loading>}
      {rules.data?.length === 0 && (
        <EmptyNote icon={Bell01} title="No alerts yet" action={add}>
          Choose an app and a limit. TX Monitor then tells you when the app passes it, and again when it is fine. To hear when an app is down, add an uptime check.
        </EmptyNote>
      )}
      {!!rules.data?.length && (
        <div className="grid items-start gap-4 @7xl:grid-cols-2">
          <Card title="What to watch" description="Slow and failing apps are checked every 30 seconds, over the last 5 minutes and at least 5 requests.">
            <RuleList rules={rules.data} />
          </Card>
          <Card title="What happened" description="The newest 50, kept for 30 days">
            <AlertHistory alerts={alerts.data ?? []} />
          </Card>
        </div>
      )}
      {creating && projects.data && <RuleDialog projects={projects.data} onClose={() => setCreating(false)} />}
    </>
  )
}
