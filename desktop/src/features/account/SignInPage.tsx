import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { TextField } from '@/components/app/TextField'
import { Button } from '@/components/base/buttons/button'
import { needsAdmin, signIn } from '@/lib/native'
import { AccountForm } from './AccountForm'
import { CreateAdminPage } from './CreateAdminPage'
import { EmailField } from './fields'
import { ResetPasswordPage } from './ResetPasswordPage'

/** For a person who is not signed in. A new server first asks for its admin account. */
export function SignInPage() {
  const setup = useQuery({ queryKey: ['account', 'setup'], queryFn: needsAdmin })
  if (setup.isPending) return <Loading>Opening TX Monitor…</Loading>
  if (setup.isError) {
    return (
      <main className="mx-auto max-w-xl p-8">
        <ErrorNote error={setup.error} onRetry={() => void setup.refetch()} />
      </main>
    )
  }
  return setup.data ? <CreateAdminPage hasToken={false} /> : <SignInForm />
}

function SignInForm() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [forgotten, setForgotten] = useState(false)
  const client = useQueryClient()
  const enter = useMutation({ mutationFn: () => signIn(email.trim(), password), onSuccess: () => client.resetQueries() })
  if (forgotten) return <ResetPasswordPage knownEmail={email} onBack={() => setForgotten(false)} />
  return (
    <AccountForm
      title="Sign in to TX Monitor"
      description="See the errors and speed of your apps, in one place."
      submitLabel="Sign in"
      canSubmit={email.trim() !== '' && password !== ''}
      pending={enter.isPending}
      error={enter.error}
      onSubmit={() => enter.mutate()}
      after={<Button color="link-gray" className="self-center" onPress={() => setForgotten(true)}>Forgot your password?</Button>}
    >
      <EmailField value={email} onValueChange={setEmail} autoFocus />
      <TextField label="Password" type="password" autoComplete="current-password" maxLength={200} value={password} onValueChange={setPassword} />
    </AccountForm>
  )
}
