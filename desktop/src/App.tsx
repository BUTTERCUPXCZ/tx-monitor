import { useQuery } from '@tanstack/react-query'
import { LayoutLeft } from '@untitledui/icons'
import { lazy, Suspense, useState } from 'react'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { PageGuard } from '@/components/app/PageGuard'
import { Sidebar } from '@/components/app/Sidebar'
import { TitleBar } from '@/components/app/TitleBar'
import { IconButton } from '@/components/base/buttons/icon-button'
import { CreateAdminPage } from '@/features/account/CreateAdminPage'
import { SignInPage } from '@/features/account/SignInPage'
import { AlertsPage } from '@/features/alerts/AlertsPage'
import { IssueDetailPage } from '@/features/issue-detail/IssueDetailPage'
import { IssuesPage } from '@/features/issues/IssuesPage'
import { LogsPage } from '@/features/logs/LogsPage'
import { ProjectsPage } from '@/features/projects/ProjectsPage'
import { SettingsPage } from '@/features/settings/SettingsPage'
import { StoragePage } from '@/features/storage/StoragePage'
import { TracePage } from '@/features/traces/TracePage'
import { TracesPage } from '@/features/traces/TracesPage'
import { useDarkMode } from '@/hooks/use-dark-mode'
import { useIsMobile } from '@/hooks/use-is-mobile'
import { useLive } from '@/hooks/use-live'
import { useRoute } from '@/hooks/use-route'
import { isSignedOut } from '@/lib/account'
import { DEFAULT_AI } from '@/lib/ai'
import { api } from '@/lib/api'
import { DEFAULT_DASHBOARD } from '@/lib/dashboard'
import { DEFAULT_FILTERS } from '@/lib/issue-query'
import { DEFAULT_LOG_FILTERS } from '@/lib/log-query'
import { getConnection } from '@/lib/native'
import { DEFAULT_PERFORMANCE, filtersFor, type Range } from '@/lib/performance'
import { toHash } from '@/lib/route'
import { DEFAULT_TRACE_FILTERS } from '@/lib/trace-query'
import { cx } from '@/utils/cx'

/** The graph library is large and only these pages need it. */
const AiPage = lazy(() => import('@/features/ai/AiPage'))
const AppsPage = lazy(() => import('@/features/performance/AppsPage'))
const DashboardsPage = lazy(() => import('@/features/dashboards/DashboardsPage'))
const PerformancePage = lazy(() => import('@/features/performance/PerformancePage'))
const UptimePage = lazy(() => import('@/features/uptime/UptimePage'))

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
  const account = useQuery({ queryKey: ['account'], queryFn: api.account, enabled: connection.data?.hasToken === true })

  if (connection.isPending) return <Loading>Opening TX Monitor…</Loading>
  if (connection.isError) {
    return (
      <main className="mx-auto max-w-xl p-8">
        <ErrorNote error={connection.error} onRetry={() => void connection.refetch()} />
      </main>
    )
  }
  if (!connection.data.hasToken || isSignedOut(account.error)) return <SignInPage />
  if (account.isPending) return <Loading>Opening TX Monitor…</Loading>
  if (account.data?.needsAdmin) return <CreateAdminPage hasToken />
  // Without an answer the pages still open. They say that the server is off, and Settings can change its address.
  return <Workspace live={live} dark={dark} onToggleTheme={() => setDark(!dark)} />
}

function Workspace({ live, dark, onToggleTheme }: { live: boolean; dark: boolean; onToggleTheme: () => void }) {
  const route = useRoute()
  const narrow = useIsMobile()
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [collapsed, setCollapsed] = useState(false)
  // Kept here, so the list looks the same after coming back from an issue.
  const [filters, setFilters] = useState(DEFAULT_FILTERS)
  const [performance, setPerformance] = useState(DEFAULT_PERFORMANCE)
  const [dashboard, setDashboard] = useState(DEFAULT_DASHBOARD)
  const [ai, setAi] = useState(DEFAULT_AI)
  const [uptimeRange, setUptimeRange] = useState<Range>('DAY')
  const [traceFilters, setTraceFilters] = useState(DEFAULT_TRACE_FILTERS)
  const [logFilters, setLogFilters] = useState(DEFAULT_LOG_FILTERS)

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
      <main className={cx('min-w-0 flex-1 overflow-y-auto bg-page', !narrow && !collapsed && 'rounded-tl-[20px]')}>
        {(narrow || collapsed) && (
          <div className="flex items-center px-3 pt-3">
            <IconButton icon={LayoutLeft} label="Open sidebar" onPress={() => (narrow ? setDrawerOpen(true) : setCollapsed(false))} />
          </div>
        )}
        {/* Pages fill the window. Their columns follow this width, which also changes with the sidebar. */}
        <div className="@container flex w-full flex-col gap-5 px-4 py-6 sm:px-10 sm:py-9">
          <PageGuard key={toHash(route)}>
            {route.view === 'issues' && <IssuesPage filters={filters} onFiltersChange={setFilters} />}
            {route.view === 'issue' && <IssueDetailPage key={route.id} id={route.id} />}
            <Suspense fallback={<Loading>Loading the graphs…</Loading>}>
              {route.view === 'performance' && route.id === undefined && <AppsPage range={performance.range === 'LIVE' ? 'HOUR' : performance.range} onRangeChange={(range) => setPerformance({ ...performance, range, moment: null })} />}
              {route.view === 'performance' && route.id !== undefined && <PerformancePage projectId={route.id} filters={filtersFor(performance, route.id)} onFiltersChange={setPerformance} />}
              {route.view === 'dashboards' && <DashboardsPage choice={dashboard} onChoiceChange={setDashboard} />}
              {route.view === 'ai' && <AiPage choice={ai} onChoiceChange={setAi} />}
              {route.view === 'uptime' && <UptimePage range={uptimeRange} onRangeChange={setUptimeRange} />}
            </Suspense>
            {route.view === 'alerts' && <AlertsPage />}
            {route.view === 'logs' && <LogsPage filters={logFilters} onFiltersChange={setLogFilters} />}
            {route.view === 'traces' && <TracesPage filters={traceFilters} onFiltersChange={setTraceFilters} />}
            {route.view === 'trace' && <TracePage key={route.traceId} traceId={route.traceId} />}
            {route.view === 'projects' && <ProjectsPage selectedId={route.id} />}
            {route.view === 'storage' && <StoragePage />}
            {route.view === 'settings' && <SettingsPage />}
          </PageGuard>
        </div>
      </main>
    </div>
  )
}
