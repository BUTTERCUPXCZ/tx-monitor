import { type ReactNode, useId } from 'react'
import { cx } from '@/utils/cx'

interface CardProps {
  title: string
  description?: ReactNode
  actions?: ReactNode
  className?: string
  children: ReactNode
}

export function Card({ title, description, actions, className, children }: CardProps) {
  const id = useId()
  return (
    <section aria-labelledby={id} className={cx('min-w-0 rounded-xl bg-primary shadow-xs ring-1 ring-secondary', className)}>
      <div className="flex flex-wrap items-center justify-between gap-3 px-5 pt-4 pb-3">
        <div className="min-w-0">
          <h2 id={id} className="text-md text-primary">{title}</h2>
          {description && <p className="text-sm text-tertiary">{description}</p>}
        </div>
        {actions}
      </div>
      {children}
    </section>
  )
}
