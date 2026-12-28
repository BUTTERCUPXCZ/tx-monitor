import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { FormDialog } from '@/components/app/FormDialog'
import { TextField } from '@/components/app/TextField'
import { ALERT_WORDS, readLimit, subjectOf } from '@/lib/alerts'
import { api } from '@/lib/api'
import type { AlertKind, AlertRule, Project } from '@/lib/types'

const KINDS = [
  { value: 'SLOW', label: 'It is slow' },
  { value: 'FAILING', label: 'It fails often' },
]

const HELP: Record<AlertKind, string> = {
  SLOW: 'You are told when more than 5 of 100 requests or page loads take longer than this.',
  FAILING: 'You are told when more requests than this fail.',
  DOWN: 'An address is checked every minute. One lost answer is common, so 2 is a good limit.',
}

interface Props {
  projects: Project[]
  /** The alert to change. Its app and kind stay the same. */
  rule?: AlertRule
  onClose: () => void
}

export function RuleDialog({ projects, rule, onClose }: Props) {
  const [projectId, setProjectId] = useState(String(rule?.projectId ?? projects[0]?.id))
  const [kind, setKind] = useState<AlertKind>(rule?.kind ?? 'SLOW')
  const [text, setText] = useState(rule ? String(rule.threshold / ALERT_WORDS[rule.kind].factor) : ALERT_WORDS.SLOW.suggested)
  const client = useQueryClient()
  const limit = readLimit(kind, text)
  const save = useMutation({
    mutationFn: (threshold: number) => (rule ? api.updateAlertRule({ ...rule, threshold }) : api.createAlertRule(Number(projectId), kind, threshold)),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['alert-rules'] })
      onClose()
    },
  })
  const changeKind = (next: string) => {
    setKind(next as AlertKind)
    setText(ALERT_WORDS[next as AlertKind].suggested)
  }
  return (
    <FormDialog
      title={rule ? `Change the limit for ${subjectOf(rule)}` : 'New alert'}
      description="The notification appears on this computer while TX Monitor is running."
      submitLabel={rule ? 'Save limit' : 'Create alert'}
      canSubmit={limit !== null}
      pending={save.isPending}
      error={save.error}
      onSubmit={() => limit !== null && save.mutate(limit)}
      onClose={onClose}
    >
      {!rule && (
        <>
          <ChoiceSelect label="App" showLabel value={projectId} onChange={setProjectId} choices={projects.map(({ id, name }) => ({ value: String(id), label: name }))} />
          <ChoiceSelect label="Tell me when" showLabel value={kind} onChange={changeKind} choices={KINDS} />
        </>
      )}
      <TextField
        label={ALERT_WORDS[kind].limitLabel}
        hint={limit === null ? `Enter a ${kind === 'DOWN' ? 'whole ' : ''}number above 0, up to ${ALERT_WORDS[kind].most}.` : HELP[kind]}
        value={text}
        onValueChange={setText}
        inputMode="decimal"
        autoComplete="off"
        autoFocus={Boolean(rule)}
      />
    </FormDialog>
  )
}
