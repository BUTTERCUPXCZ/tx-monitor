const WIDTH = 240
const HEIGHT = 32

/** A small line without a scale, for the shape only. The numbers stand beside it. */
export function Spark({ values }: { values: number[] }) {
  const most = Math.max(...values)
  if (values.length < 2 || most <= 0) return <span aria-hidden className="block h-8" />
  const path = values
    .map((value, index) => `${index ? 'L' : 'M'}${((index / (values.length - 1)) * WIDTH).toFixed(1)} ${(HEIGHT - 2 - (value / most) * (HEIGHT - 4)).toFixed(1)}`)
    .join('')
  return (
    <svg aria-hidden viewBox={`0 0 ${WIDTH} ${HEIGHT}`} preserveAspectRatio="none" className="block h-8 w-full">
      <path d={path} fill="none" stroke="var(--chart-main)" strokeWidth={1.5} strokeLinejoin="round" vectorEffect="non-scaling-stroke" />
    </svg>
  )
}
