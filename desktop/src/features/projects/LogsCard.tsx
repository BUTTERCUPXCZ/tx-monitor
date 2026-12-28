import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Card } from '@/components/app/Card'
import { ErrorNote } from '@/components/app/Notice'
import { Badge } from '@/components/base/badges/badges'
import { Button } from '@/components/base/buttons/button'
import { api } from '@/lib/api'
import type { Project } from '@/lib/types'

/** Logs are off until someone decides that this app may save them. */
export function LogsCard({ project }: { project: Project }) {
  const client = useQueryClient()
  const save = useMutation({
    mutationFn: (storeLogs: boolean) => api.updateProject({ ...project, storeLogs }),
    onSuccess: () => client.invalidateQueries(),
  })
  const on = project.storeLogs
  return (
    <Card
      title="Save logs"
      description="Keep what this app writes to its log for 7 days, to search it and see it next to errors."
      actions={
        <div className="flex items-center gap-3">
          <Badge color={on ? 'success' : 'gray'}>{on ? 'On' : 'Off'}</Badge>
          <Button color={on ? 'secondary' : 'primary'} isLoading={save.isPending} onPress={() => save.mutate(!on)}>{on ? 'Turn off' : 'Turn on'}</Button>
        </div>
      }
    >
      <div className="flex flex-col gap-3 px-5 pb-5 text-sm text-tertiary">
        <p>
          {on
            ? 'After you turn this off, logs that are already saved are still deleted only after 7 days.'
            : 'Logs can hold private text. Passwords, emails, amounts and long numbers are hidden before saving, but names and addresses cannot be recognised.'}
        </p>
        {save.error && <ErrorNote error={save.error} />}
      </div>
    </Card>
  )
}
