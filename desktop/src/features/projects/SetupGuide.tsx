import { useQuery } from '@tanstack/react-query'
import { Card } from '@/components/app/Card'
import { CopyButton } from '@/components/app/CopyButton'
import { PLATFORM_NAMES } from '@/lib/format'
import { getSettings } from '@/lib/native'
import type { Project } from '@/lib/types'
import { setupSteps } from './setup-steps'

export function SetupGuide({ project }: { project: Project }) {
  const settings = useQuery({ queryKey: ['settings'], queryFn: getSettings })
  const key = project.keys.find((candidate) => candidate.active)?.publicKey
  const steps = key && settings.data ? setupSteps(project.platform, settings.data.server, key) : []
  return (
    <Card title={`Connect a ${PLATFORM_NAMES[project.platform]} app`} description="Follow these steps in order. Your key is already filled in.">
      {!key && <p className="px-5 pb-5 text-sm text-tertiary">All keys are off. Turn one on or add a new one to see the steps.</p>}
      <ol className="flex flex-col gap-4 px-5 pb-5">
        {steps.map((step, index) => (
          <li key={step.title}>
            <div className="flex items-center justify-between gap-3">
              <p className="text-sm font-medium text-secondary">{index + 1}. {step.title}</p>
              <CopyButton text={step.code} label={`Copy step ${index + 1}`} />
            </div>
            <pre className="mt-1 overflow-x-auto rounded-lg bg-secondary p-3 font-mono text-sm text-primary">{step.code}</pre>
          </li>
        ))}
      </ol>
      {steps.length > 0 && (
        <p className="border-t border-secondary px-5 py-4 text-sm text-tertiary">
          Done? Cause an error in your app. It appears under Issues within a few seconds.
        </p>
      )}
    </Card>
  )
}
