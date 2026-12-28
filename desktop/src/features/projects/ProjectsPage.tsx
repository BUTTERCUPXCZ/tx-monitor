import { useQuery } from '@tanstack/react-query'
import { Folder, Plus } from '@untitledui/icons'
import { useState } from 'react'
import { NavButton } from '@/components/application/app-navigation/nav-button'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Button } from '@/components/base/buttons/button'
import { useNow } from '@/hooks/use-now'
import { navigate } from '@/hooks/use-route'
import { api } from '@/lib/api'
import { connectionOf, STATE_WORDS } from '@/lib/connection'
import { PLATFORM_NAMES } from '@/lib/format'
import { CreateProjectDialog } from './CreateProjectDialog'
import { ProjectPanel } from './ProjectPanel'

/** Short, because people wait here for the first data of a new app. */
const RELOAD_MS = 3_000

export function ProjectsPage({ selectedId }: { selectedId?: number }) {
  const [creating, setCreating] = useState(false)
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects, refetchInterval: RELOAD_MS })
  const now = useNow()
  const selected = projects.data?.find((project) => project.id === selectedId) ?? projects.data?.[0]
  return (
    <>
      <PageHeader
        title="Projects"
        description="The apps you watch. Add one project for each frontend or backend."
        actions={<Button iconLeading={Plus} onPress={() => setCreating(true)}>New project</Button>}
      />
      {projects.isPending && <Loading>Loading projects…</Loading>}
      {projects.isError && <ErrorNote error={projects.error} onRetry={() => void projects.refetch()} />}
      {projects.isSuccess && !selected && (
        <div className="rounded-xl bg-primary shadow-xs ring-1 ring-secondary">
          <EmptyNote icon={Folder} title="No projects yet">Create one for each frontend or backend app you want to watch.</EmptyNote>
        </div>
      )}
      {selected && (
        <div className="grid items-start gap-4 lg:grid-cols-[15rem_minmax(0,1fr)]">
          <nav aria-label="Projects" className="rounded-xl bg-primary p-2 shadow-xs ring-1 ring-secondary">
            {projects.data?.map((project) => (
              <NavButton key={project.id} current={project.id === selected.id} detail={`${PLATFORM_NAMES[project.platform]} · ${STATE_WORDS[connectionOf(project, now).state]}`} onPress={() => navigate({ view: 'projects', id: project.id })}>
                {project.name}
              </NavButton>
            ))}
          </nav>
          <ProjectPanel key={selected.id} project={selected} />
        </div>
      )}
      {creating && <CreateProjectDialog onClose={() => setCreating(false)} />}
    </>
  )
}
