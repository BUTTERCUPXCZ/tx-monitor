import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Trash01 } from '@untitledui/icons'
import { type FormEvent, useState } from 'react'
import { Card } from '@/components/app/Card'
import { ErrorNote } from '@/components/app/Notice'
import { TextField } from '@/components/app/TextField'
import { Tab, TabList, TabPanel, Tabs } from '@/components/application/tabs/tabs'
import { Button } from '@/components/base/buttons/button'
import { api } from '@/lib/api'
import type { Platform, Project } from '@/lib/types'
import { DeleteProjectDialog } from './DeleteProjectDialog'
import { KeysCard } from './KeysCard'
import { LogsCard } from './LogsCard'
import { SetupGuide } from './SetupGuide'

const CODE_EXAMPLE: Record<Platform, string> = { REACT: '/src/', SPRING_BOOT: 'com.tradexpress.shop', FASTAPI: 'app' }

const toList = (text: string) => text.split(',').map((part) => part.trim()).filter(Boolean)

export function ProjectPanel({ project }: { project: Project }) {
  return (
    <Tabs className="min-w-0 gap-4">
      <TabList type="button-minimal" aria-label={project.name} className="w-fit">
        <Tab id="connect">Connect your app</Tab>
        <Tab id="keys">Keys</Tab>
        <Tab id="settings">Settings</Tab>
      </TabList>
      <TabPanel id="connect"><SetupGuide project={project} /></TabPanel>
      <TabPanel id="keys"><KeysCard project={project} /></TabPanel>
      <TabPanel id="settings" className="flex flex-col gap-5">
        <ProjectForm project={project} />
        <LogsCard project={project} />
        <DeleteCard project={project} />
      </TabPanel>
    </Tabs>
  )
}

function DeleteCard({ project }: { project: Project }) {
  const [deleting, setDeleting] = useState(false)
  return (
    <Card
      title="Delete this project"
      description="Also deletes its keys, issues, errors, performance data and logs."
      actions={<Button color="secondary-destructive" iconLeading={Trash01} onPress={() => setDeleting(true)}>Delete project</Button>}
    >
      <div className="pb-1" />
      {deleting && <DeleteProjectDialog project={project} onClose={() => setDeleting(false)} />}
    </Card>
  )
}

function ProjectForm({ project }: { project: Project }) {
  const [name, setName] = useState(project.name)
  const [packages, setPackages] = useState(project.appPackages.join(', '))
  const client = useQueryClient()
  const save = useMutation({
    mutationFn: () => api.updateProject({ ...project, name: name.trim(), appPackages: toList(packages) }),
    onSuccess: () => client.invalidateQueries(),
  })
  const changed = name.trim() !== project.name || toList(packages).join() !== project.appPackages.join()
  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (changed && name.trim()) save.mutate()
  }
  return (
    <Card title="Project settings">
      <form onSubmit={submit} className="flex flex-col gap-4 px-5 pb-5">
        <TextField label="Name" value={name} onValueChange={setName} maxLength={100} />
        <TextField
          label="Which code is yours? (optional)"
          hint={`You can leave this empty. Fill it in only if library code is shown as yours, for example ${CODE_EXAMPLE[project.platform]}. Separate several with commas.`}
          value={packages}
          onValueChange={setPackages}
          spellCheck={false}
        />
        {save.error && <ErrorNote error={save.error} />}
        <div className="flex items-center gap-3">
          <Button type="submit" isDisabled={!changed || !name.trim()} isLoading={save.isPending}>Save changes</Button>
          <span role="status" className="text-sm text-tertiary">{save.isSuccess && !changed ? 'Saved' : ''}</span>
        </div>
      </form>
    </Card>
  )
}
