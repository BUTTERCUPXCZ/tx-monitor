import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { FormDialog } from '@/components/app/FormDialog'
import { TextField } from '@/components/app/TextField'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { PLATFORM_NAMES } from '@/lib/format'
import type { Platform } from '@/lib/types'

const PLATFORMS = Object.entries(PLATFORM_NAMES).map(([value, label]) => ({ value, label }))

export function CreateProjectDialog({ onClose }: { onClose: () => void }) {
  const [name, setName] = useState('')
  const [platform, setPlatform] = useState<Platform>('REACT')
  const client = useQueryClient()
  const create = useMutation({
    mutationFn: () => api.createProject(name.trim(), platform),
    onSuccess: async (project) => {
      await client.invalidateQueries({ queryKey: ['projects'] })
      navigate({ view: 'projects', id: project.id })
      onClose()
    },
  })
  return (
    <FormDialog
      title="New project"
      description="You get a key and setup steps after creating it."
      submitLabel="Create project"
      canSubmit={name.trim() !== ''}
      pending={create.isPending}
      error={create.error}
      onSubmit={() => create.mutate()}
      onClose={onClose}
    >
      <TextField label="Name" value={name} onValueChange={setName} maxLength={100} autoFocus placeholder="TX Navigator web" />
      <ChoiceSelect label="Built with" showLabel value={platform} onChange={(value) => setPlatform(value as Platform)} choices={PLATFORMS} />
    </FormDialog>
  )
}
