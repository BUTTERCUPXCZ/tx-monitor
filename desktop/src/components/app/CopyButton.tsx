import { Check, Copy01 } from '@untitledui/icons'
import { writeText } from '@tauri-apps/plugin-clipboard-manager'
import { useEffect, useState } from 'react'
import { IconButton } from '@/components/base/buttons/icon-button'

const SHOWN_MS = 2_000

export function CopyButton({ text, label }: { text: string; label: string }) {
  const [result, setResult] = useState<'idle' | 'copied' | 'failed'>('idle')
  useEffect(() => {
    if (result === 'idle') return
    const timer = setTimeout(() => setResult('idle'), SHOWN_MS)
    return () => clearTimeout(timer)
  }, [result])
  const copy = () => writeText(text).then(() => setResult('copied'), () => setResult('failed'))
  const message = { idle: '', copied: 'Copied', failed: 'Copying failed' }[result]
  return (
    <span className="inline-flex shrink-0 items-center gap-1">
      <span role="status" className="text-sm text-tertiary">{message}</span>
      <IconButton icon={result === 'copied' ? Check : Copy01} label={label} onPress={() => void copy()} />
    </span>
  )
}
