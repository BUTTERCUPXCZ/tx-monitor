import { useState } from 'react'
import { Card } from '@/components/app/Card'
import { CopyButton } from '@/components/app/CopyButton'
import { Button } from '@/components/base/buttons/button'
import type { EventDetail, StackFrame } from '@/lib/types'
import { describePlace } from '@/lib/words'
import { cx } from '@/utils/cx'

/** Shows the exact place in the developer's own code first, and the full path on request. */
export function StackTrace({ event }: { event: EventDetail }) {
  const { frames, error } = event
  const [showAll, setShowAll] = useState(false)
  const own = frames.filter((frame) => frame.inApp)
  const place = own[0]

  return (
    <Card
      title="Where it happened"
      description={place ? 'Start here: this is your own code' : undefined}
      actions={error.stacktrace && <CopyButton text={error.stacktrace} label="Copy the full stack trace" />}
    >
      {place && (
        <div className="mx-5 mb-4 rounded-lg bg-brand-primary px-4 py-3 ring-1 ring-brand ring-inset">
          <p className="font-mono text-md font-semibold text-primary [overflow-wrap:anywhere]">{describePlace(place)}</p>
          <p className="mt-0.5 text-sm text-tertiary">in the function <span className="font-mono text-secondary [overflow-wrap:anywhere]">{place.function}</span></p>
        </div>
      )}
      {!place && (
        <p className="px-5 pb-4 text-sm text-tertiary">
          {error.stacktrace ? 'None of the steps are in your own code. The full path may still help.' : 'This error was sent without its place in the code.'}
        </p>
      )}
      {error.stacktrace && (
        <div className="px-5 pb-4">
          <Button color="secondary" aria-expanded={showAll} onPress={() => setShowAll(!showAll)}>
            {showAll ? 'Hide the full path' : `Show the full path${frames.length > 0 ? ` (${frames.length} ${frames.length === 1 ? 'step' : 'steps'})` : ''}`}
          </Button>
        </div>
      )}
      {showAll && (frames.length > 0 ? <FrameList frames={frames} /> : <RawTrace text={error.stacktrace ?? ''} />)}
    </Card>
  )
}

const FrameList = ({ frames }: { frames: StackFrame[] }) => (
  <div className="border-t border-secondary pt-3 pb-2">
    <p className="px-5 pb-2 text-sm text-tertiary">Newest step first. Your own code is bold; the rest is library code.</p>
    <ol>
      {frames.map((frame, index) => (
        <li key={index} className={cx('px-5 py-1.5 font-mono text-sm [overflow-wrap:anywhere]', frame.inApp ? 'bg-brand-primary font-semibold text-primary' : 'text-tertiary')}>
          {frame.function} <span className="font-normal">– {describePlace(frame)}</span>
        </li>
      ))}
    </ol>
  </div>
)

const RawTrace = ({ text }: { text: string }) => (
  <pre className="max-h-120 overflow-auto border-t border-secondary px-5 py-4 font-mono text-sm text-secondary">{text}</pre>
)
