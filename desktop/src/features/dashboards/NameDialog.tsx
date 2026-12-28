import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { FormDialog } from '@/components/app/FormDialog'
import { TextField } from '@/components/app/TextField'
import { api } from '@/lib/api'
import type { Dashboard } from '@/lib/types'

interface Props {
  /** The dashboard to rename. Without it, a new one is created. */
  dashboard?: Dashboard
  onClose: () => void
  onSaved?: (dashboard: Dashboard) => void
}

export function NameDialog({ dashboard, onClose, onSaved }: Props) {
  const [name, setName] = useState(dashboard?.name ?? '')
  const client = useQueryClient()
  const save = useMutation({
    mutationFn: () => (dashboard ? api.updateDashboard({ ...dashboard, name: name.trim() }) : api.createDashboard(name.trim(), [])),
    onSuccess: async (saved) => {
      await client.invalidateQueries({ queryKey: ['dashboards'] })
      onSaved?.(saved)
      onClose()
    },
  })
  return (
    <FormDialog
      title={dashboard ? 'Rename dashboard' : 'New dashboard'}
      description={dashboard ? 'The graphs stay the same.' : 'It starts empty. You then add the graphs you want, from any app.'}
      submitLabel={dashboard ? 'Rename' : 'Create dashboard'}
      canSubmit={name.trim() !== ''}
      pending={save.isPending}
      error={save.error}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <TextField label="Name" value={name} onValueChange={setName} maxLength={100} autoFocus placeholder="Morning check" />
    </FormDialog>
  )
}
