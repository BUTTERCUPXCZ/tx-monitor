import type { FormEvent, ReactNode } from 'react'
import { Heading } from 'react-aria-components'
import { Dialog, Modal, ModalOverlay } from '@/components/application/modals/modal'
import { Button } from '@/components/base/buttons/button'
import { ErrorNote } from './Notice'

interface FormDialogProps {
  title: string
  description: ReactNode
  submitLabel: string
  destructive?: boolean
  canSubmit: boolean
  pending: boolean
  error: Error | null
  onSubmit: () => void
  onClose: () => void
  children?: ReactNode
}

export function FormDialog({ title, description, submitLabel, destructive, canSubmit, pending, error, onSubmit, onClose, children }: FormDialogProps) {
  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (canSubmit && !pending) onSubmit()
  }
  return (
    <ModalOverlay isOpen isDismissable={!pending} onOpenChange={(open) => !open && onClose()}>
      <Modal className="max-w-120">
        <Dialog>
          <form onSubmit={submit} className="flex flex-col gap-5 p-6">
            <div>
              <Heading slot="title" className="text-lg text-primary">{title}</Heading>
              <p className="mt-1 text-sm text-tertiary">{description}</p>
            </div>
            {children}
            {error && <ErrorNote error={error} />}
            <div className="flex justify-end gap-3">
              <Button color="secondary" onPress={onClose} isDisabled={pending}>Cancel</Button>
              <Button type="submit" color={destructive ? 'primary-destructive' : 'primary'} isDisabled={!canSubmit} isLoading={pending}>
                {submitLabel}
              </Button>
            </div>
          </form>
        </Dialog>
      </Modal>
    </ModalOverlay>
  )
}
