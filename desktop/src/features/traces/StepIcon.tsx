import { Code02, Database01, Globe02, Inbox01, Monitor01, Send01, Server01, Stars01 } from '@untitledui/icons'
import type { TraceStep } from '@/lib/types'

const ICONS = {
  PAGE: Monitor01,
  SERVER: Server01,
  CLIENT: Globe02,
  AI: Stars01,
  PRODUCER: Send01,
  CONSUMER: Inbox01,
  INTERNAL: Code02,
}

/** Shows what kind of work a step without inner steps is. The text beside it says the same. */
export function StepIcon({ step: { kind, attributes } }: { step: TraceStep }) {
  const Icon = attributes['db.system.name'] ? Database01 : ICONS[kind]
  return (
    <span aria-hidden className="flex size-6 shrink-0 items-center justify-center rounded-md bg-primary ring-1 ring-primary ring-inset">
      <Icon className="size-3.5 text-fg-quaternary" />
    </span>
  )
}
