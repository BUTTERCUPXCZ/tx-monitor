import { useId } from 'react'
import { Select } from '@/components/base/select/select'

export interface Choice {
  value: string
  label: string
}

interface ChoiceSelectProps {
  label: string
  value: string
  onChange: (value: string) => void
  choices: readonly Choice[]
  /** Shows the label above the field instead of only to screen readers. */
  showLabel?: boolean
  className?: string
}

/** Navigator's select works with plain texts; this adds values that differ from what is shown. */
export function ChoiceSelect({ label, value, onChange, choices, showLabel, className }: ChoiceSelectProps) {
  const id = useId()
  const selected = choices.find((choice) => choice.value === value)
  return (
    <div className={className}>
      <span id={id} className={showLabel ? 'mb-1.5 block text-sm font-medium text-secondary' : 'sr-only'}>{label}</span>
      <Select
        aria-labelledby={id}
        value={selected?.label ?? value}
        onValueChange={(text) => onChange(choices.find((choice) => choice.label === text)?.value ?? '')}
        options={choices.map((choice) => choice.label)}
        className={showLabel ? undefined : 'text-sm'}
      />
    </div>
  )
}
