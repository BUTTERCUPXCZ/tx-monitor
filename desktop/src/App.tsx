import { useQuery } from '@tanstack/react-query'
import { LayoutLeft } from '@untitledui/icons'
import { useState } from 'react'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { Sidebar } from '@/components/app/Sidebar'
import { TitleBar } from '@/components/app/TitleBar'
import { IconButton } from '@/components/base/buttons/icon-button'
import { ConnectPage } from '@/features/connect/ConnectPage'
import { IssueDetailPage } from '@/features/issue-detail/IssueDetailPage'
import { IssuesPage } from '@/features/issues/IssuesPage'
import { ProjectsPage } from '@/features/projects/ProjectsPage'
import { SettingsPage } from '@/features/settings/SettingsPage'
import { useDarkMode } from '@/hooks/use-dark-mode'
import { useIsMobile } from '@/hooks/use-is-mobile'
import { useLive } from '@/hooks/use-live'
import { useRoute } from '@/hooks/use-route'
import { DEFAULT_FILTERS } from '@/lib/issue-query'
import { getConnection } from '@/lib/native'

export default function App() {
  return (
    <div className="flex h-svh flex-col bg-canvas">
      <TitleBar />
      <div className="min-h-0 flex-1 overflow-y-auto"><Content /></div>
    </div>
  )
}

function Content() {
  const [dark, setDark] = useDarkMode()
  const live = useLive()
  const connection = useQuery({ queryKey: ['connection'], queryFn: getConnection })

  if (connection.isPending) return <Loading>Opening TX Monitor…</Loading>
  if (connection.isError) {
    return (
      <main className="mx-auto max-w-xl p-8">
        <ErrorNote error={connection.error} onRetry={() => void connection.refetch()} />
      </main>
    )
  }
  if (!connection.data.hasToken) return <ConnectPage />
  return <Workspace live={live} dark={dark} onToggleTheme={() => setDark(!dark)} />
}

function Workspace({ live, dark, onToggleTheme }: { live: boolean; dark: boolean; onToggleTheme: () => void }) {
  const route = useRoute()
  const narrow = useIsMobile()
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [collapsed, setCollapsed] = useState(false)
  // Kept here, so the list looks the same after coming back from an issue.
  const [filters, setFilters] = useState(DEFAULT_FILTERS)

  return (
    <div className="flex h-full">
      <Sidebar
        route={route}
        live={live}
        dark={dark}
        onToggleTheme={onToggleTheme}
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        collapsed={collapsed}
        onCollapse={() => setCollapsed(true)}
      />
      <main className="min-w-0 flex-1 overflow-y-auto">
        {(narrow || collapsed) && (
          <div className="flex items-center gap-2 border-b border-secondary bg-primary px-3 py-2">
            <IconButton icon={LayoutLeft} label="Open sidebar" onPress={() => (narrow ? setDrawerOpen(true) : setCollapsed(false))} />
            <span className="font-heading text-md font-semibold text-brand-primary">TX Monitor</span>
          </div>
        )}
        <div className="mx-auto flex w-full max-w-7xl flex-col gap-5 px-4 py-6 sm:px-6">
          {route.view === 'issues' && <IssuesPage filters={filters} onFiltersChange={setFilters} />}
          {route.view === 'issue' && <IssueDetailPage key={route.id} id={route.id} />}
          {route.view === 'projects' && <ProjectsPage selectedId={route.id} />}
          {route.view === 'settings' && <SettingsPage />}
        </div>
      </main>
    </div>
  )
}
