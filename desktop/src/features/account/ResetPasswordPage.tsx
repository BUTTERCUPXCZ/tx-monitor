import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Button } from '@/components/base/buttons/button'
import { isPasswordReady, looksLikeEmail } from '@/lib/account'
import { resetPassword } from '@/lib/native'
import { cleanToken } from '@/lib/token'
import { AccountForm } from './AccountForm'
import { AccessTokenField, EmailField, NewPasswordFields } from './fields'

export function ResetPasswordPage({ knownEmail, onBack }: { knownEmail: string; onBack: () => void }) {
  const [token, setToken] = useState('')
  const [email, setEmail] = useState(knownEmail)
  const [password, setPassword] = useState('')
  const [repeated, setRepeated] = useState('')
  const client = useQueryClient()
  const reset = useMutation({ mutationFn: () => resetPassword(cleanToken(token), email.trim(), password), onSuccess: () => client.resetQueries() })
  return (
    <AccountForm
      title="Choose a new password"
      description="This also signs you out on every other computer."
      submitLabel="Save and sign in"
      canSubmit={cleanToken(token) !== '' && looksLikeEmail(email) && isPasswordReady(password, repeated)}
      pending={reset.isPending}
      error={reset.error}
      onSubmit={() => reset.mutate()}
      after={<Button color="link-gray" className="self-center" onPress={onBack}>Back to sign in</Button>}
    >
      <AccessTokenField value={token} onValueChange={setToken} />
      <EmailField value={email} onValueChange={setEmail} />
      <NewPasswordFields label="New password" value={password} onValueChange={setPassword} repeated={repeated} onRepeatedChange={setRepeated} />
    </AccountForm>
  )
}
