import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { FormDialog } from '@/components/app/FormDialog'
import { ErrorNote } from '@/components/app/Notice'
import { Badge } from '@/components/base/badges/badges'
import { Button } from '@/components/base/buttons/button'
import { ALERT_WORDS, limitText, subjectOf } from '@/lib/alerts'
import { api } from '@/lib/api'
import { timeAgo } from '@/lib/format'
import type { AlertRule } from '@/lib/types'
import { RuleDialog } from './RuleDialog'

export function RuleList({ rules }: { rules: AlertRule[] }) {
  const [changing, setChanging] = useState<AlertRule | null>(null)
  const [deleting, setDeleting] = useState<AlertRule | null>(null)
  const client = useQueryClient()
  const refresh = () => Promise.all([client.invalidateQueries({ queryKey: ['alert-rules'] }), client.invalidateQueries({ queryKey: ['alerts'] })])
  const toggle = useMutation({ mutationFn: (rule: AlertRule) => api.updateAlertRule({ ...rule, active: !rule.active }), onSuccess: refresh })
  const remove = useMutation({
    mutationFn: (rule: AlertRule) => api.deleteAlertRule(rule.id),
    onSuccess: async () => {
      await refresh()
      setDeleting(null)
    },
  })
  return (
    <>
      {toggle.error && <div className="px-5 pb-3"><ErrorNote error={toggle.error} /></div>}
      <ul className="border-t border-secondary px-5">
        {rules.map((rule) => (
          <li key={rule.id} className="flex flex-wrap items-center gap-x-4 gap-y-2 border-b border-secondary py-3 last:border-b-0">
            <div className="min-w-0 flex-1 basis-60">
              <p className="text-sm font-medium text-primary [overflow-wrap:anywhere]">{subjectOf(rule)} {ALERT_WORDS[rule.kind].problem}</p>
              <p className="text-sm text-tertiary">{limitText(rule.kind, rule.threshold, rule.platform)}</p>
            </div>
            <State rule={rule} />
            <div className="flex items-center gap-1">
              <Button color="tertiary" onPress={() => setChanging(rule)}>Change limit</Button>
              <Button color="tertiary" isDisabled={toggle.isPending} onPress={() => toggle.mutate(rule)}>{rule.active ? 'Turn off' : 'Turn on'}</Button>
              {/* The alert of an uptime check goes away with its check. */}
              {rule.kind !== 'DOWN' && <Button color="tertiary" onPress={() => setDeleting(rule)}>Delete</Button>}
            </div>
          </li>
        ))}
      </ul>
      {changing && <RuleDialog projects={[]} rule={changing} onClose={() => setChanging(null)} />}
      {deleting && (
        <FormDialog
          title="Delete this alert?"
          description={`You are no longer told when ${deleting.projectName} ${ALERT_WORDS[deleting.kind].problem}. Its history is deleted too.`}
          submitLabel="Delete alert"
          destructive
          canSubmit
          pending={remove.isPending}
          error={remove.error}
          onSubmit={() => remove.mutate(deleting)}
          onClose={() => setDeleting(null)}
        />
      )}
    </>
  )
}

function State({ rule }: { rule: AlertRule }) {
  if (!rule.active) return <Badge color="gray">Off</Badge>
  if (rule.firingSince) return <Badge color="error">{`${rule.kind === 'DOWN' ? 'Down' : 'Over the limit'}, started ${timeAgo(rule.firingSince)}`}</Badge>
  return <Badge color="success">Watching</Badge>
}
