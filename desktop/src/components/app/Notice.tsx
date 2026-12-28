import type { FC, ReactNode } from 'react'
import { AlertCircle } from '@untitledui/icons'
import { Button } from '@/components/base/buttons/button'
import { FeaturedIcon } from '@/components/foundations/featured-icon'

interface EmptyNoteProps {
  icon: FC<{ className?: string }>
  title: string
  children: ReactNode
  action?: ReactNode
}

/** Fills a list that has nothing to show, and says why. */
export const EmptyNote = ({ icon, title, children, action }: EmptyNoteProps) => (
  <div className="flex flex-col items-center gap-3 px-6 py-14 text-center">
    <FeaturedIcon icon={icon} size="lg" />
    <div>
      <p className="text-md font-semibold text-primary">{title}</p>
      <p className="mt-1 max-w-[48ch] text-sm text-tertiary">{children}</p>
    </div>
    {action}
  </div>
)

export const ErrorNote = ({ error, onRetry }: { error: Error; onRetry?: () => void }) => (
  <div role="alert" className="flex flex-wrap items-center gap-3 rounded-xl bg-error-primary px-4 py-3 text-sm text-error-primary">
    <AlertCircle aria-hidden="true" className="size-5 shrink-0" />
    <p className="min-w-0 flex-1">{error.message}</p>
    {onRetry && <Button color="secondary" onPress={onRetry}>Try again</Button>}
  </div>
)

export const Loading = ({ children }: { children: ReactNode }) => (
  <p role="status" className="px-6 py-14 text-center text-md text-tertiary">{children}</p>
)
