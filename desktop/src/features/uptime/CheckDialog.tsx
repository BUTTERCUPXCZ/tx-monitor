import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { FormDialog } from '@/components/app/FormDialog'
import { TextField } from '@/components/app/TextField'
import { api } from '@/lib/api'
import type { Project, UptimeCheck } from '@/lib/types'
import { isWebAddress } from '@/lib/uptime'

interface Props {
  projects: Project[]
  /** The check to change. It stays with its app. */
  check?: UptimeCheck
  onClose: () => void
}

export function CheckDialog({ projects, check, onClose }: Props) {
  const [projectId, setProjectId] = useState(String(projects[0]?.id))
  const [name, setName] = useState(check?.name ?? '')
  const [url, setUrl] = useState(check?.url ?? '')
  const client = useQueryClient()
  const project = projects.find(({ id }) => String(id) === projectId)
  const finalName = name.trim() || (check?.name ?? project?.name ?? '')
  const save = useMutation({
    mutationFn: () => (check ? api.updateCheck({ ...check, name: finalName, url: url.trim() }) : api.createCheck(Number(projectId), finalName, url.trim())),
    onSuccess: async () => {
      await client.invalidateQueries()
      onClose()
    },
  })
  const wrong = url.trim() !== '' && !isWebAddress(url.trim())
  return (
    <FormDialog
      title={check ? `Change ${check.name}` : 'New check'}
      description="You are notified after 2 failed checks in a row. You can change this under Alerts."
      submitLabel={check ? 'Save' : 'Create check'}
      canSubmit={isWebAddress(url.trim())}
      pending={save.isPending}
      error={save.error}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      {!check && (
        <ChoiceSelect label="App" showLabel value={projectId} onChange={setProjectId} choices={projects.map(({ id, name: label }) => ({ value: String(id), label }))} />
      )}
      <TextField
        label="Address"
        hint={wrong ? 'Start with http:// or https://, without a password.' : 'Any page or health address of the app. An error status such as 404 or 500 counts as down.'}
        value={url}
        onValueChange={setUrl}
        maxLength={2_000}
        spellCheck={false}
        autoComplete="off"
        placeholder="http://localhost:8080/health"
        autoFocus
      />
      <TextField label="Name" value={name} onValueChange={setName} maxLength={100} placeholder={check?.name ?? project?.name} />
    </FormDialog>
  )
}
