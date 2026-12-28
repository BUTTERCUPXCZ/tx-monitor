import { useQuery } from '@tanstack/react-query'
import { Activity, AlertTriangle, BarChartSquare02, Bell01, Dataflow03, File06, Folder, LayoutLeft, LineChartUp01, Moon01, Settings01, Stars01, Sun, XClose } from '@untitledui/icons'
import type { ReactNode } from 'react'
import { NavButton } from '@/components/application/app-navigation/nav-button'
import { Dialog, Modal, ModalOverlay } from '@/components/application/modals/modal'
import { IconButton } from '@/components/base/buttons/icon-button'
import { navigate } from '@/hooks/use-route'
import { useIsMobile } from '@/hooks/use-is-mobile'
import { api } from '@/lib/api'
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

/** TX Navigator's sidebar with TX Monitor's menu: a column in wide windows, a drawer in narrow ones. */
export function Sidebar(props: SidebarProps) {
  const narrow = useIsMobile()
  if (!narrow) {
    if (props.collapsed) return null
    return (
      <aside aria-label="Sidebar" className="w-64 shrink-0 border-r border-secondary">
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

function SidebarContent({ route, live, dark, onToggleTheme, onClose, close }: SidebarProps & { close: ReactNode }) {
  const rules = useQuery({ queryKey: ['alert-rules'], queryFn: api.alertRules })
  const firing = rules.data?.filter((rule) => rule.firingSince !== null).length ?? 0
  const go = (target: Route) => () => {
    navigate(target)
    onClose()
  }
  return (
    <div className="flex h-full flex-col bg-primary">
      <div className="flex items-center gap-3 px-4 pt-5 pb-3">
        <span className="flex size-8 shrink-0 items-center justify-center rounded-md bg-brand-950 text-xs font-semibold text-white ring-1 ring-secondary_alt ring-inset" aria-hidden>
          TX
        </span>
        <p className="min-w-0 flex-1 truncate font-heading text-md font-semibold text-brand-primary">TX Monitor</p>
        {close}
      </div>
      <nav aria-label="Main menu" className="min-h-0 flex-1 overflow-y-auto px-3 pt-2 pb-4">
        <ul className="flex flex-col">
          <li className="py-px"><NavButton icon={AlertTriangle} current={route.view === 'issues' || route.view === 'issue'} onPress={go({ view: 'issues' })}>Issues</NavButton></li>
          <li className="py-px"><NavButton icon={LineChartUp01} current={route.view === 'performance'} onPress={go({ view: 'performance' })}>Performance</NavButton></li>
          <li className="py-px"><NavButton icon={Dataflow03} current={route.view === 'traces' || route.view === 'trace'} onPress={go({ view: 'traces' })}>Traces</NavButton></li>
          <li className="py-px"><NavButton icon={BarChartSquare02} current={route.view === 'dashboards'} onPress={go({ view: 'dashboards' })}>Dashboards</NavButton></li>
          <li className="py-px"><NavButton icon={Activity} current={route.view === 'uptime'} onPress={go({ view: 'uptime' })}>Uptime</NavButton></li>
          <li className="py-px"><NavButton icon={Stars01} current={route.view === 'ai'} onPress={go({ view: 'ai' })}>AI</NavButton></li>
          <li className="py-px"><NavButton icon={Bell01} detail={firing > 0 && `${firing} active now`} current={route.view === 'alerts'} onPress={go({ view: 'alerts' })}>Alerts</NavButton></li>
          <li className="py-px"><NavButton icon={File06} current={route.view === 'logs'} onPress={go({ view: 'logs' })}>Logs</NavButton></li>
          <li className="py-px"><NavButton icon={Folder} current={route.view === 'projects'} onPress={go({ view: 'projects' })}>Projects</NavButton></li>
          <li className="py-px"><NavButton icon={Settings01} current={route.view === 'settings'} onPress={go({ view: 'settings' })}>Settings</NavButton></li>
        </ul>
      </nav>
      <div className="flex items-center gap-2 px-5 pt-2 pb-4">
        <p role="status" className="flex min-w-0 flex-1 items-center gap-2 text-sm text-tertiary">
          <span aria-hidden className={cx('size-2 shrink-0 rounded-full', live ? 'bg-fg-success-primary' : 'bg-fg-warning-primary')} />
          {live ? 'Live updates on' : 'Connecting…'}
        </p>
        <IconButton icon={dark ? Sun : Moon01} label={dark ? 'Use light theme' : 'Use dark theme'} onPress={onToggleTheme} />
      </div>
    </div>
  )
}
