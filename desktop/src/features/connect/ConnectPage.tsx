import { useMutation, useQueryClient } from '@tanstack/react-query'
import { type FormEvent, useState } from 'react'
import { ErrorNote } from '@/components/app/Notice'
import { TextField } from '@/components/app/TextField'
import { Button } from '@/components/base/buttons/button'
import { Checkbox } from '@/components/base/checkbox/checkbox'
import { saveToken } from '@/lib/native'
import { cleanToken } from '@/lib/token'

const Code = ({ children }: { children: string }) => <code className="rounded-sm bg-secondary px-1.5 py-0.5 font-mono text-sm text-primary">{children}</code>

/** First start: explains where the access token is and asks for it once. */
export function ConnectPage() {
  const [text, setText] = useState('')
  const [visible, setVisible] = useState(false)
  const client = useQueryClient()
  const save = useMutation({ mutationFn: saveToken, onSuccess: () => client.invalidateQueries() })
  const token = cleanToken(text)
  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (token) save.mutate(token)
  }
  return (
    <main className="flex min-h-full items-center justify-center bg-canvas p-4">
      <form onSubmit={submit} className="flex w-full max-w-130 flex-col gap-6 rounded-2xl bg-primary p-8 shadow-lg ring-1 ring-secondary">
        <div>
          <h1 className="text-display-xs text-primary">Welcome to TX Monitor</h1>
          <p className="mt-2 text-md text-tertiary">See the errors in your apps, in one place. Connect once to start.</p>
        </div>
        <ol className="flex list-decimal flex-col gap-2 pl-5 text-md text-secondary marker:font-semibold marker:text-tertiary">
          <li>Open the <Code>tx-monitor</Code> folder in VS Code.</li>
          <li>Open the file named <Code>.env</Code>.</li>
          <li>Copy the line that starts with <Code>TXM_ACCESS_TOKEN</Code>.</li>
          <li>Paste it below.</li>
        </ol>
        <div className="flex flex-col gap-3">
          <TextField
            label="Access token"
            hint="You do this only once. It is kept safely in your system keychain."
            type={visible ? 'text' : 'password'}
            autoComplete="off"
            spellCheck={false}
            autoFocus
            value={text}
            onValueChange={(value) => {
              setText(value)
              save.reset()
            }}
          />
          <Checkbox isSelected={visible} onChange={setVisible} label="Show the token" />
        </div>
        {save.error && <ErrorNote error={save.error} />}
        <Button type="submit" size="lg" isDisabled={!token} isLoading={save.isPending}>Connect</Button>
      </form>
    </main>
  )
}
