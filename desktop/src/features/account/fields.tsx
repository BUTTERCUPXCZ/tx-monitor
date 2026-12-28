import { useState } from 'react'
import { TextField } from '@/components/app/TextField'
import { Checkbox } from '@/components/base/checkbox/checkbox'
import { passwordProblem, SHORTEST_PASSWORD } from '@/lib/account'

interface FieldProps {
  value: string
  onValueChange: (value: string) => void
}

export const EmailField = (props: FieldProps & { autoFocus?: boolean }) => (
  <TextField label="Email" type="email" autoComplete="username" spellCheck={false} maxLength={254} {...props} />
)

export const AccessTokenField = (props: FieldProps) => (
  <TextField
    label="Access token"
    hint="The line that starts with TXM_ACCESS_TOKEN in the .env file of the tx-monitor folder. It proves that this server is yours."
    type="password"
    autoComplete="off"
    spellCheck={false}
    {...props}
  />
)

interface NewPasswordProps extends FieldProps {
  label?: string
  repeated: string
  onRepeatedChange: (value: string) => void
}

/** A new password, typed twice, because a typing mistake would lock the person out. */
export function NewPasswordFields({ label = 'Password', value, onValueChange, repeated, onRepeatedChange }: NewPasswordProps) {
  const [visible, setVisible] = useState(false)
  const type = visible ? 'text' : 'password'
  const problem = passwordProblem(value, repeated)
  return (
    <>
      <TextField label={label} hint={`At least ${SHORTEST_PASSWORD} characters. A few words are easy to remember.`} type={type} autoComplete="new-password" value={value} onValueChange={onValueChange} />
      <TextField label={`${label} again`} type={type} autoComplete="new-password" value={repeated} onValueChange={onRepeatedChange} />
      {problem && <p role="status" className="text-sm text-error-primary">{problem}</p>}
      <Checkbox isSelected={visible} onChange={setVisible} label="Show the password" />
    </>
  )
}
