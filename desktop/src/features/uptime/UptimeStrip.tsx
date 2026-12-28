import { useState } from 'react'
import { momentText, type Range, RANGE_WORDS } from '@/lib/performance'
import type { UptimePoint } from '@/lib/types'
import { pointText, uptimeText } from '@/lib/uptime'
import { cx } from '@/utils/cx'

interface Props {
  name: string
  points: UptimePoint[]
  range: Range
  stepMs: number
}

/** One bar for each step. Failed ones are also taller, so colour is not the only sign. */
export function UptimeStrip({ name, points, range, stepMs }: Props) {
  const [pointed, setPointed] = useState<UptimePoint | null>(null)
  const summary = uptimeText(points, RANGE_WORDS[range])
  const from = pointed && Date.parse(pointed.time)
  return (
    <div>
      <div role="img" aria-label={`${name}: ${summary}`} className="flex h-10 items-stretch" onMouseLeave={() => setPointed(null)}>
        {points.map((point) => (
          <span key={point.time} className="flex min-w-0 flex-1 items-end px-px hover:bg-primary_hover" onMouseEnter={() => setPointed(point)}>
            <span className={cx('w-full rounded-xs', barStyle(point))} />
          </span>
        ))}
      </div>
      <p className="mt-2 text-sm text-tertiary tabular-nums">
        {pointed && from !== null ? `${momentText({ from, to: from + stepMs }, range)}: ${pointText(pointed)}` : summary}
      </p>
    </div>
  )
}

function barStyle({ count, failed }: UptimePoint): string {
  if (count === 0) return 'h-1 bg-quaternary'
  return failed > 0 ? 'h-full bg-(--chart-failed)' : 'h-3/5 bg-fg-success-primary'
}
