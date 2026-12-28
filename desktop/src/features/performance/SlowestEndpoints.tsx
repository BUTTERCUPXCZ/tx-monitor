import { Button as AriaButton } from 'react-aria-components'
import { Card } from '@/components/app/Card'
import { formatCount } from '@/lib/format'
import { duration, percent, share } from '@/lib/performance'
import type { EndpointNumbers } from '@/lib/types'
import { cx } from '@/utils/cx'

interface Props {
  title: string
  endpoints: EndpointNumbers[]
  selected: string | null
  onSelect: (endpoint: string | null) => void
}

export function SlowestEndpoints({ title, endpoints, selected, onSelect }: Props) {
  const slowest = Math.max(...endpoints.map((endpoint) => endpoint.slowMs), 1)
  return (
    <Card title={title} description="By their “Slow” time. Select one to see only its requests.">
      <ul className="px-2 pb-3">
        {endpoints.map((row) => (
          <li key={row.endpoint}>
            <AriaButton
              aria-pressed={row.endpoint === selected}
              onPress={() => onSelect(row.endpoint === selected ? null : row.endpoint)}
              className={cx(
                'block w-full rounded-lg px-3 py-2 text-left text-sm outline-focus-ring hover:bg-primary_hover focus-visible:outline-2 focus-visible:-outline-offset-2',
                row.endpoint === selected && 'bg-secondary',
              )}
            >
              <span className="flex items-baseline justify-between gap-4">
                <span className="min-w-0 truncate font-medium text-primary">{row.endpoint}</span>
                <span className="shrink-0 font-semibold text-primary tabular-nums">{duration(row.slowMs)}</span>
              </span>
              <span aria-hidden className="mt-1.5 block h-2 rounded-r-sm bg-(--chart-second)" style={{ width: `max(2px, ${(row.slowMs / slowest) * 100}%)` }} />
              <span className="mt-1 block text-tertiary">
                {duration(row.typicalMs)} typical · {formatCount(row.count)} {row.count === 1 ? 'time' : 'times'}
                {row.failed > 0 && ` · ${percent(share(row.failed, row.count))} failed`}
              </span>
            </AriaButton>
          </li>
        ))}
      </ul>
    </Card>
  )
}
