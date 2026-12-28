import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Plus } from '@untitledui/icons'
import { Card } from '@/components/app/Card'
import { CopyButton } from '@/components/app/CopyButton'
import { ErrorNote } from '@/components/app/Notice'
import { Badge } from '@/components/base/badges/badges'
import { Button } from '@/components/base/buttons/button'
import { api } from '@/lib/api'
import type { Project, ProjectKey } from '@/lib/types'

export function KeysCard({ project }: { project: Project }) {
  const client = useQueryClient()
  const refresh = () => client.invalidateQueries({ queryKey: ['projects'] })
  const add = useMutation({ mutationFn: () => api.addKey(project.id), onSuccess: refresh })
  const toggle = useMutation({ mutationFn: (key: ProjectKey) => api.setKeyActive(key.id, !key.active), onSuccess: refresh })
  const error = add.error ?? toggle.error
  return (
    <Card
      title="Project keys"
      description="Your app uses this key to send its errors here. It cannot be used to read them."
      actions={<Button color="secondary" iconLeading={Plus} isLoading={add.isPending} onPress={() => add.mutate()}>Add key</Button>}
    >
      {error && <div className="px-5 pb-3"><ErrorNote error={error} /></div>}
      <ul className="border-t border-secondary px-5">
        {project.keys.map((key) => (
          <li key={key.id} className="flex flex-wrap items-center gap-x-3 gap-y-1 border-b border-secondary py-2.5 last:border-b-0">
            <code className="min-w-0 flex-1 font-mono text-sm text-primary [overflow-wrap:anywhere]">{key.publicKey}</code>
            <Badge color={key.active ? 'success' : 'gray'}>{key.active ? 'On' : 'Off'}</Badge>
            <CopyButton text={key.publicKey} label="Copy key" />
            <Button color="tertiary" isDisabled={toggle.isPending} onPress={() => toggle.mutate(key)}>{key.active ? 'Turn off' : 'Turn on'}</Button>
          </li>
        ))}
      </ul>
    </Card>
  )
}
