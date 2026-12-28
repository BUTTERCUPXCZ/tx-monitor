import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { TextField } from '@/components/app/TextField'
import { isPasswordReady, looksLikeEmail } from '@/lib/account'
import { createAdmin } from '@/lib/native'
import { cleanToken } from '@/lib/token'
import { AccountForm } from './AccountForm'
import { AccessTokenField, EmailField, NewPasswordFields } from './fields'

/** @param hasToken this computer was connected with the access token before, so it is not asked again */
export function CreateAdminPage({ hasToken }: { hasToken: boolean }) {
  const [token, setToken] = useState('')
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [repeated, setRepeated] = useState('')
  const client = useQueryClient()
  const create = useMutation({
    mutationFn: () => createAdmin(hasToken ? null : cleanToken(token), name.trim(), email.trim(), password),
    onSuccess: () => client.resetQueries(),
  })
  return (
    <AccountForm
      title="Create your admin account"
      description="From now on you sign in with your email and password. Your projects and data stay as they are."
      submitLabel="Create account"
      canSubmit={(hasToken || cleanToken(token) !== '') && name.trim() !== '' && looksLikeEmail(email) && isPasswordReady(password, repeated)}
      pending={create.isPending}
      error={create.error}
      onSubmit={() => create.mutate()}
    >
      {!hasToken && <AccessTokenField value={token} onValueChange={setToken} />}
      <TextField label="Name" autoComplete="name" maxLength={100} autoFocus value={name} onValueChange={setName} />
      <EmailField value={email} onValueChange={setEmail} />
      <NewPasswordFields value={password} onValueChange={setPassword} repeated={repeated} onRepeatedChange={setRepeated} />
    </AccountForm>
  )
}
