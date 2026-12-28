import type { ReactNode } from 'react'

interface PageHeaderProps {
  title: string
  description?: ReactNode
  /** Shown above the title, such as a way back. */
  before?: ReactNode
  actions?: ReactNode
}

export const PageHeader = ({ title, description, before, actions }: PageHeaderProps) => (
  <header className="flex flex-col gap-3">
    {before}
    <div className="flex flex-wrap items-start justify-between gap-x-6 gap-y-3">
      <div className="min-w-0 flex-1">
        <h1 className="text-display-sm font-medium tracking-tight text-primary [overflow-wrap:anywhere]">{title}</h1>
        {description && <div className="mt-1 text-md text-tertiary [overflow-wrap:anywhere]">{description}</div>}
      </div>
      {actions && <div className="flex shrink-0 flex-wrap items-center gap-2">{actions}</div>}
    </div>
  </header>
)
