import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { FormDialog } from '@/components/app/FormDialog'
import { TextField } from '@/components/app/TextField'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import type { Project } from '@/lib/types'

export function DeleteProjectDialog({ project, onClose }: { project: Project; onClose: () => void }) {
  const [typed, setTyped] = useState('')
  const client = useQueryClient()
  const remove = useMutation({
    mutationFn: () => api.deleteProject(project.id),
    onSuccess: async () => {
      navigate({ view: 'projects' })
      onClose()
      await client.invalidateQueries()
    },
  })
  return (
    <FormDialog
      title={`Delete ${project.name}?`}
      description="This also deletes its keys, issues, errors, alerts and measurements. It cannot be undone."
      submitLabel="Delete project"
      destructive
      canSubmit={typed === project.name}
      pending={remove.isPending}
      error={remove.error}
      onSubmit={() => remove.mutate()}
      onClose={onClose}
    >
      <TextField label={`Type "${project.name}" to confirm`} value={typed} onValueChange={setTyped} autoFocus autoComplete="off" />
    </FormDialog>
  )
}
