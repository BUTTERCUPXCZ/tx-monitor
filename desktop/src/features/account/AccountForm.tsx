import type { FormEvent, ReactNode } from 'react'
import { ErrorNote } from '@/components/app/Notice'
import { Button } from '@/components/base/buttons/button'

interface Props {
  title: string
  description: string
  submitLabel: string
  canSubmit: boolean
  pending: boolean
  error: Error | null
  onSubmit: () => void
  children: ReactNode
  /** Shown below the button, such as a link to another form. */
  after?: ReactNode
}

/** A form in the middle of the window, for everything before the first page. */
export function AccountForm({ title, description, submitLabel, canSubmit, pending, error, onSubmit, children, after }: Props) {
  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (canSubmit && !pending) onSubmit()
  }
  return (
    <main className="flex min-h-full items-center justify-center bg-canvas p-4">
      <form onSubmit={submit} className="flex w-full max-w-110 flex-col gap-5 rounded-2xl bg-primary p-8 shadow-lg ring-1 ring-secondary">
        <div>
          <h1 className="text-display-xs text-primary">{title}</h1>
          <p className="mt-2 text-md text-tertiary">{description}</p>
        </div>
        {children}
        {error && <ErrorNote error={error} />}
        <Button type="submit" size="lg" isDisabled={!canSubmit} isLoading={pending}>{submitLabel}</Button>
        {after}
      </form>
    </main>
  )
}
