import { AlertCircle, CheckCircle, Clock, SlashCircle01 } from '@untitledui/icons'
import { type Health, HEALTH_WORDS } from '@/lib/attention'
import { cx } from '@/utils/cx'

const MARKS: Record<Health, { icon: typeof Clock; color: string }> = {
  ok: { icon: CheckCircle, color: 'text-fg-success-primary' },
  slow: { icon: Clock, color: 'text-fg-warning-primary' },
  failing: { icon: AlertCircle, color: 'text-fg-error-primary' },
  silent: { icon: SlashCircle01, color: 'text-fg-warning-primary' },
  waiting: { icon: Clock, color: 'text-fg-quaternary' },
  quiet: { icon: Clock, color: 'text-fg-quaternary' },
}

/** How an app is doing. Without visible words, screen readers still hear them. */
export function HealthMark({ health, words }: { health: Health; words?: boolean }) {
  const { icon: Icon, color } = MARKS[health]
  return (
    <span className="inline-flex items-center gap-1.5 text-sm whitespace-nowrap text-secondary">
      <Icon aria-hidden className={cx('size-4 shrink-0', color)} />
      <span className={cx(!words && 'sr-only')}>{HEALTH_WORDS[health]}</span>
    </span>
  )
}
