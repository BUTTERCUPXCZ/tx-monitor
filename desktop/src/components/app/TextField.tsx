import { type ComponentProps, useId } from 'react'
import { Input } from '@/components/base/input/input'

interface TextFieldProps extends Omit<ComponentProps<typeof Input>, 'onChange' | 'value' | 'id'> {
  label: string
  hint?: string
  value: string
  onValueChange: (value: string) => void
}

export function TextField({ label, hint, value, onValueChange, ...props }: TextFieldProps) {
  const id = useId()
  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block text-sm font-medium text-secondary">{label}</label>
      <Input
        {...props}
        id={id}
        value={value}
        onChange={(event) => onValueChange(event.target.value)}
        aria-describedby={hint ? `${id}-hint` : undefined}
      />
      {hint && <p id={`${id}-hint`} className="mt-1.5 text-sm text-tertiary">{hint}</p>}
    </div>
  )
}
