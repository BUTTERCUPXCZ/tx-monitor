import { useQuery } from '@tanstack/react-query'
import { type ReactNode, useState } from 'react'
import { Card } from '@/components/app/Card'
import { Choice } from '@/components/app/Choice'
import { CopyButton } from '@/components/app/CopyButton'
import { Button } from '@/components/base/buttons/button'
import { setupCommand } from '@/lib/connection'
import { PLATFORM_NAMES } from '@/lib/format'
import { getSettings } from '@/lib/native'
import type { Project } from '@/lib/types'
import { cx } from '@/utils/cx'
import { ConnectionCard } from './ConnectionCard'
import { type SetupStep, setupSteps } from './setup-steps'

type Speed = 'normal' | 'live'

export function SetupGuide({ project }: { project: Project }) {
  const [speed, setSpeed] = useState<Speed>('normal')
  const [byHand, setByHand] = useState(false)
  const settings = useQuery({ queryKey: ['settings'], queryFn: getSettings })
  const key = project.keys.find((candidate) => candidate.active)?.publicKey
  const server = settings.data?.server
  const react = project.platform === 'REACT'
  const start = react
    ? 'Add the one line that the command shows you, then start your app as usual.'
    : 'Start your app with the command that is shown at the end. It loads the settings and OpenTelemetry.'
  return (
    <div className="@container flex flex-col gap-4">
      <ConnectionCard project={project} />
      <Card
        title={`Connect a ${PLATFORM_NAMES[project.platform]} app`}
        description={byHand ? 'Follow these steps in order. Your key is already filled in.' : 'One command prepares your app. Your key is already filled in.'}
        actions={key && <Button color="link-gray" onPress={() => setByHand(!byHand)}>{byHand ? 'Use one command' : 'Set up by hand'}</Button>}
      >
        {!key && <p className="px-5 pb-5 text-sm text-tertiary">All keys are off. Turn one on or add a new one to see the steps.</p>}
        {key && server && byHand && <Steps steps={setupSteps(project.platform, server, key)} />}
        {key && server && !byHand && (
          <ol className="flex flex-col gap-5 px-5 pb-5">
            <Step number={1} title="Open a terminal in the folder of your app and run this" wrap code={setupCommand(project.platform, server, key, speed === 'live')}>
              <p className="mt-2 text-sm text-tertiary">
                It first lists what it will do and asks you. It does not change your code. For Linux and macOS.
              </p>
              {!react && (
                <div className="mt-3 flex flex-wrap items-center gap-3">
                  <span className="text-sm text-secondary">Send memory and CPU</span>
                  <Choice<Speed> label="How often to send memory and CPU" value={speed} choices={{ normal: 'Every 10 seconds', live: 'Every 2 seconds' }} onChange={setSpeed} />
                  <span className="text-sm text-tertiary">{speed === 'live' ? 'Smoother Live graphs, but 5 times more data' : 'Best for most apps'}</span>
                </div>
              )}
            </Step>
            <Step number={2} title={start} />
            <Step number={3} title="Use your app once. The connection above changes to Connected" />
          </ol>
        )}
      </Card>
    </div>
  )
}

const Steps = ({ steps }: { steps: SetupStep[] }) => (
  <ol className="flex flex-col gap-4 px-5 pb-5">
    {steps.map((step, index) => <Step key={step.title} number={index + 1} {...step} />)}
  </ol>
)

const Step = ({ number, title, code, wrap, children }: { number: number; title: string; code?: string; wrap?: boolean; children?: ReactNode }) => (
  <li>
    <div className="flex items-center justify-between gap-3">
      <p className="text-sm font-medium text-secondary">{number}. {title}</p>
      {code && <CopyButton text={code} label={`Copy step ${number}`} />}
    </div>
    {code && <pre className={cx('mt-1 overflow-x-auto rounded-lg bg-secondary p-3 font-mono text-sm text-primary', wrap && 'whitespace-pre-wrap wrap-anywhere')}>{code}</pre>}
    {children}
  </li>
)
