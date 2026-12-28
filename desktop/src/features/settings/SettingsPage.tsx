import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { type FormEvent, useState } from 'react'
import { Card } from '@/components/app/Card'
import { ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { TextField } from '@/components/app/TextField'
import { Button } from '@/components/base/buttons/button'
import { Checkbox } from '@/components/base/checkbox/checkbox'
import { api } from '@/lib/api'
import { formatCount } from '@/lib/format'
import { forgetToken, getSettings, saveSettings } from '@/lib/native'
import type { Settings } from '@/lib/types'

export function SettingsPage() {
  const settings = useQuery({ queryKey: ['settings'], queryFn: getSettings })
  return (
    <>
      <PageHeader title="Settings" />
      {settings.isPending && <Loading>Loading settings…</Loading>}
      {settings.isError && <ErrorNote error={settings.error} onRetry={() => void settings.refetch()} />}
      {settings.data && <SettingsForm key={settings.data.server} settings={settings.data} />}
    </>
  )
}

function SettingsForm({ settings }: { settings: Settings }) {
  const [server, setServer] = useState(settings.server)
  const client = useQueryClient()
  const save = useMutation({ mutationFn: saveSettings, onSuccess: () => client.invalidateQueries() })
  const submit = (event: FormEvent) => {
    event.preventDefault()
    save.mutate({ ...settings, server })
  }
  return (
    <>
      {save.error && <ErrorNote error={save.error} />}
      <div className="grid gap-4 @4xl:grid-cols-2">
        <Card title="Window and notifications">
          <div className="flex flex-col gap-4 px-5 pb-5">
            <Checkbox
              isSelected={settings.notifications}
              onChange={(notifications) => save.mutate({ ...settings, notifications })}
              label="Notify me about alerts, new issues and issues that come back"
              hint="Issues only while TX Monitor is not the active window. Alerts always."
            />
            <Checkbox
              isSelected={settings.closeToTray}
              onChange={(closeToTray) => save.mutate({ ...settings, closeToTray })}
              label="Keep running in the tray when I close the window"
              hint="Quit from the tray icon's menu."
            />
          </div>
        </Card>
        <Card title="Server">
          <form onSubmit={submit} className="flex flex-col gap-4 px-5 pb-5">
            <TextField label="Address" hint="Only addresses on this computer work for now." value={server} onValueChange={setServer} spellCheck={false} />
            <Button type="submit" className="self-start" isDisabled={server.trim() === settings.server} isLoading={save.isPending}>Save address</Button>
          </form>
        </Card>
        <ServerHealth />
        <SignOut />
      </div>
    </>
  )
}

function ServerHealth() {
  const status = useQuery({ queryKey: ['status'], queryFn: api.status })
  return (
    <Card title="Errors that could not be saved">
      <div className="px-5 pb-5 text-sm text-tertiary">
        {status.isError ? <ErrorNote error={status.error} onRetry={() => void status.refetch()} /> : (
          <p>
            {status.data === undefined && 'Checking…'}
            {status.data?.failedEvents === 0 && 'None. Every received error was saved.'}
            {!!status.data?.failedEvents && `${formatCount(status.data.failedEvents)} failed every attempt. They stay in the Kafka topic events.failed for 14 days.`}
          </p>
        )}
      </div>
    </Card>
  )
}

function SignOut() {
  const client = useQueryClient()
  const forget = useMutation({ mutationFn: forgetToken, onSuccess: () => client.resetQueries() })
  return (
    <Card title="Access token" description="Stored in your system keychain." actions={<Button color="secondary" isLoading={forget.isPending} onPress={() => forget.mutate()}>Remove token</Button>}>
      <div className="px-5 pb-1">{forget.error && <ErrorNote error={forget.error} />}</div>
    </Card>
  )
}
