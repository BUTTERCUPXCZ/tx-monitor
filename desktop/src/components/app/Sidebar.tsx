import { useQuery } from '@tanstack/react-query'
import { Activity, AlertTriangle, BarChartSquare02, Bell01, Dataflow03, File06, Folder, HardDrive, LayoutLeft, LineChartUp01, Moon01, Settings01, Stars01, Sun, XClose } from '@untitledui/icons'
import type { ReactNode } from 'react'
import { NavButton } from '@/components/application/app-navigation/nav-button'
import { Dialog, Modal, ModalOverlay } from '@/components/application/modals/modal'
import { IconButton } from '@/components/base/buttons/icon-button'
import { navigate } from '@/hooks/use-route'
import { useIsMobile } from '@/hooks/use-is-mobile'
import { api } from '@/lib/api'
import { DEFAULT_FILTERS } from '@/lib/issue-query'
import type { Route } from '@/lib/route'
import { cx } from '@/utils/cx'

interface SidebarProps {
  route: Route
  live: boolean
  dark: boolean
  onToggleTheme: () => void
  /** Drawer state in narrow windows. */
  open: boolean
  onClose: () => void
  /** Hidden by the collapse button in wide windows. */
  collapsed: boolean
  onCollapse: () => void
}

/** The menu in three groups: a column in wide windows, a drawer in narrow ones. */
export function Sidebar(props: SidebarProps) {
  const narrow = useIsMobile()
  if (!narrow) {
    if (props.collapsed) return null
    return (
      <aside aria-label="Sidebar" className="w-64 shrink-0">
        <SidebarContent {...props} close={<IconButton icon={LayoutLeft} label="Hide sidebar" onPress={props.onCollapse} />} />
      </aside>
    )
  }
  return (
    <ModalOverlay isOpen={props.open} onOpenChange={(open) => !open && props.onClose()} isDismissable className="justify-start p-0! sm:justify-start">
      <Modal className="h-dvh max-h-dvh w-75 rounded-l-none rounded-r-2xl sm:rounded-l-none">
        <Dialog aria-label="Sidebar" className="h-full">
          <SidebarContent {...props} close={<IconButton icon={XClose} label="Close sidebar" onPress={props.onClose} />} />
        </Dialog>
      </Modal>
    </ModalOverlay>
  )
}

const GROUPS: { name: string; pages: { name: string; icon: typeof Folder; route: Route; also?: Route['view'] }[] }[] = [
  {
    name: 'Watch',
    pages: [
      { name: 'Dashboards', icon: BarChartSquare02, route: { view: 'dashboards' } },
      { name: 'Issues', icon: AlertTriangle, route: { view: 'issues' }, also: 'issue' },
      { name: 'Performance', icon: LineChartUp01, route: { view: 'performance' } },
      { name: 'Uptime', icon: Activity, route: { view: 'uptime' } },
      { name: 'Alerts', icon: Bell01, route: { view: 'alerts' } },
    ],
  },
  {
    name: 'Look deeper',
    pages: [
      { name: 'Traces', icon: Dataflow03, route: { view: 'traces' }, also: 'trace' },
      { name: 'Logs', icon: File06, route: { view: 'logs' } },
      { name: 'AI', icon: Stars01, route: { view: 'ai' } },
    ],
  },
  {
    name: 'Set up',
    pages: [
      { name: 'Projects', icon: Folder, route: { view: 'projects' } },
      { name: 'Storage', icon: HardDrive, route: { view: 'storage' } },
      { name: 'Settings', icon: Settings01, route: { view: 'settings' } },
    ],
  },
]

function SidebarContent({ route, live, dark, onToggleTheme, onClose, close }: SidebarProps & { close: ReactNode }) {
  const rules = useQuery({ queryKey: ['alert-rules'], queryFn: api.alertRules })
  const issues = useQuery({ queryKey: ['issues', DEFAULT_FILTERS], queryFn: () => api.issues(DEFAULT_FILTERS) })
  const counts: Partial<Record<Route['view'], number>> = {
    issues: issues.data?.total,
    alerts: rules.data?.filter((rule) => rule.active && rule.firingSince !== null).length,
  }
  const go = (target: Route) => () => {
    navigate(target)
    onClose()
  }
  return (
    <div className="flex h-full flex-col bg-canvas">
      <nav aria-label="Main menu" className="flex min-h-0 flex-1 flex-col gap-6 overflow-y-auto px-4 pt-4 pb-4">
        {GROUPS.map(({ name, pages }) => (
          <div key={name}>
            <p id={`menu-${name}`} className="px-3 pb-1.5 text-xs text-quaternary">{name}</p>
            <ul aria-labelledby={`menu-${name}`}>
              {pages.map((page) => (
                <li key={page.name} className="py-px">
                  <NavButton icon={page.icon} current={route.view === page.route.view || route.view === page.also} count={counts[page.route.view]} onPress={go(page.route)}>{page.name}</NavButton>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
      <div className="flex items-center gap-1 pt-2 pr-3 pb-4 pl-7">
        <p role="status" className="flex min-w-0 flex-1 items-center gap-2 text-sm whitespace-nowrap text-tertiary">
          <span aria-hidden className={cx('size-2 shrink-0 rounded-full', live ? 'bg-fg-success-primary' : 'bg-fg-warning-primary')} />
          {live ? 'Live updates on' : 'Connecting…'}
        </p>
        <IconButton icon={dark ? Sun : Moon01} label={dark ? 'Use light theme' : 'Use dark theme'} onPress={onToggleTheme} />
        {close}
      </div>
    </div>
  )
}
