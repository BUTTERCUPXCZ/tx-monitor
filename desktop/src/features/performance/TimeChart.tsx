import { Bar, CartesianGrid, ComposedChart, Line, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { ChartTooltip } from '@/components/application/charts/charts-base'
import { axisTime, evenTicks, liveTicks, type Moment, momentText, type Range } from '@/lib/performance'
import { cx } from '@/utils/cx'

export interface Series<T> {
  name: string
  color: string
  /** Null leaves a gap, for times without data. */
  value: (point: T) => number | null
}

interface Props<T> {
  label: string
  points: T[]
  series: Series<T>[]
  isEmpty: (point: T) => boolean
  emptyText: string
  shape: 'line' | 'bar'
  format: (value: number) => string
  range: Range
  stepMs: number
  moment?: Moment | null
  onSelect?: (moment: Moment) => void
  /** The scale reaches at least this value, so tiny numbers do not look large. */
  atLeast: number
}

const AXIS = { axisLine: false, tickLine: false, tick: { fill: 'var(--color-text-tertiary)', fontSize: 12 } } as const

/** One graph over time. Pointing shows exact values and a click can select that moment. */
export function TimeChart<T extends { time: string }>(props: Props<T>) {
  const { label, points, series, isEmpty, shape, format, range, moment, stepMs, onSelect, atLeast } = props
  const data = points.map((point) => ({ time: Date.parse(point.time), point }))
  const read = (value: Series<T>['value']) => (row: (typeof data)[number]) => value(row.point)
  const ticks = evenTicks(Math.max(atLeast, ...points.flatMap((point) => series.map(({ value }) => value(point) ?? 0))))
  const live = range === 'LIVE' ? liveTicks(data.map(({ time }) => time)) : undefined
  // Without any value, Recharts only draws the scale when it may ignore the data.
  const nothing = points.every((point) => series.every(({ value }) => value(point) === null))
  const select = (time: unknown) => {
    const row = data.find((candidate) => candidate.time === time)
    if (row && !isEmpty(row.point)) onSelect?.({ from: row.time, to: row.time + stepMs })
  }
  return (
    <div role="group" aria-label={label} className={cx('h-56 px-3 pb-3 [&_.recharts-surface]:outline-none', onSelect && '[&_.recharts-surface]:cursor-pointer')}>
      <ResponsiveContainer>
        <ComposedChart data={data} syncId="time" syncMethod="value" barGap={1} margin={{ top: 8, right: 16, bottom: 0, left: 0 }} onClick={(state) => select(state.activeLabel)}>
          <CartesianGrid stroke="var(--color-border-secondary)" />
          <XAxis
            {...AXIS}
            dataKey="time"
            tickFormatter={(time: number) => (live ? (live.find((tick) => tick.time === time)?.text ?? '') : axisTime(time, range))}
            minTickGap={48}
            {...(live && { ticks: live.map(({ time }) => time), interval: 0 })}
          />
          <YAxis {...AXIS} width={64} tickFormatter={format} ticks={ticks} domain={[0, ticks.at(-1) ?? atLeast]} allowDataOverflow={nothing} />
          <Tooltip
            isAnimationActive={false}
            filterNull={false}
            cursor={{ stroke: 'var(--color-border-primary)' }}
            content={({ active, payload }) => {
              const row = payload[0]?.payload as (typeof data)[number] | undefined
              return active && row ? <Values row={row.point} {...props} /> : null
            }}
          />
          {moment && <ReferenceLine x={moment.from} stroke="var(--color-border-brand)" strokeWidth={10} strokeOpacity={0.3} zIndex={-50} />}
          {series.map(({ name, color, value }) =>
            shape === 'bar' ? (
              <Bar key={name} name={name} dataKey={read(value)} fill={color} maxBarSize={24} radius={[2, 2, 0, 0]} isAnimationActive={false} />
            ) : (
              <Line
                key={name}
                name={name}
                dataKey={read(value)}
                stroke={color}
                strokeWidth={2}
                strokeLinecap="round"
                isAnimationActive={false}
                activeDot={{ r: 4, stroke: 'var(--color-bg-primary)', strokeWidth: 2 }}
                dot={({ cx: x, cy: y, index }) => (isAlone(points.map(isEmpty), index) ? <circle key={index} cx={x} cy={y} r={3} fill={color} /> : <g key={index} />)}
              />
            ),
          )}
        </ComposedChart>
      </ResponsiveContainer>
    </div>
  )
}

/** A line needs two neighbours; a value between two gaps would be invisible without a dot. */
const isAlone = (empty: boolean[], index: number) => !empty[index] && (empty[index - 1] ?? true) && (empty[index + 1] ?? true)

function Values<T extends { time: string }>({ row, series, isEmpty, emptyText, format, range, stepMs, onSelect }: { row: T } & Props<T>) {
  const empty = isEmpty(row)
  const from = Date.parse(row.time)
  const values = series.flatMap(({ name, color, value }) => {
    const number = value(row)
    return number === null ? [] : [{ name, color, value: format(number) }]
  })
  return (
    <ChartTooltip title={momentText({ from, to: from + stepMs }, range)} values={empty ? [] : values}>
      {empty && <p className="text-tooltip-supporting-text">{emptyText}</p>}
      {!empty && onSelect && <p className="text-tooltip-supporting-text">Click to see these requests</p>}
    </ChartTooltip>
  )
}
