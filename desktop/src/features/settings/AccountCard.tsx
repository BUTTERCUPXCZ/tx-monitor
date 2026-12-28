import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { FormDialog } from '@/components/app/FormDialog'
import { ErrorNote } from '@/components/app/Notice'
import { TextField } from '@/components/app/TextField'
import { Badge } from '@/components/base/badges/badges'
import { Button } from '@/components/base/buttons/button'
import { NewPasswordFields } from '@/features/account/fields'
import { isPasswordReady } from '@/lib/account'
import { api } from '@/lib/api'
import { signOut } from '@/lib/native'

export function AccountCard() {
  const [changing, setChanging] = useState(false)
  const [changed, setChanged] = useState(false)
  const client = useQueryClient()
  const account = useQuery({ queryKey: ['account'], queryFn: api.account })
  const leave = useMutation({ mutationFn: signOut, onSuccess: () => client.resetQueries() })
  return (
    <Card title="My account">
      <div className="flex flex-col gap-4 px-5 pb-5">
        {account.data?.email && (
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <div className="min-w-0">
              <p className="truncate text-sm font-medium text-primary">{account.data.name}</p>
              <p className="truncate text-sm text-tertiary">{account.data.email}</p>
            </div>
            <Badge color="gray">Admin</Badge>
          </div>
        )}
        {account.error && <ErrorNote error={account.error} onRetry={() => void account.refetch()} />}
        {leave.error && <ErrorNote error={leave.error} />}
        {changed && <p role="status" className="text-sm text-tertiary">Your password was changed. Other computers were signed out.</p>}
        <div className="flex flex-wrap gap-3">
          <Button color="secondary" onPress={() => setChanging(true)}>Change password</Button>
          <Button color="secondary" isLoading={leave.isPending} onPress={() => leave.mutate()}>Sign out</Button>
        </div>
      </div>
      {changing && (
        <PasswordDialog
          onClose={() => setChanging(false)}
          onChanged={() => {
            setChanging(false)
            setChanged(true)
          }}
        />
      )}
    </Card>
  )
}

function PasswordDialog({ onClose, onChanged }: { onClose: () => void; onChanged: () => void }) {
  const [current, setCurrent] = useState('')
  const [password, setPassword] = useState('')
  const [repeated, setRepeated] = useState('')
  const change = useMutation({ mutationFn: () => api.changePassword(current, password), onSuccess: onChanged })
  return (
    <FormDialog
      title="Change password"
      description="This signs you out on every other computer."
      submitLabel="Change password"
      canSubmit={current !== '' && isPasswordReady(password, repeated)}
      pending={change.isPending}
      error={change.error}
      onSubmit={() => change.mutate()}
      onClose={onClose}
    >
      <TextField label="Current password" type="password" autoComplete="current-password" maxLength={200} autoFocus value={current} onValueChange={setCurrent} />
      <NewPasswordFields label="New password" value={password} onValueChange={setPassword} repeated={repeated} onRepeatedChange={setRepeated} />
    </FormDialog>
  )
}
