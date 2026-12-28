import { cx } from '@/utils/cx'

/** Deeper steps stay at this level, so their names keep enough room. */
const MOST_LEVELS = 10
const LINE = 'absolute border-(--color-border-control)'

interface Props {
  /** One for each level: whether the line goes on below this row. */
  lines: boolean[]
  /** Starts the line to the steps inside. */
  hasInside: boolean
}

/** Connects a step with the one it is inside, as the branches of a tree. */
export function TreeLines({ lines, hasInside }: Props) {
  const shown = lines.slice(-MOST_LEVELS)
  return (
    <>
      {shown.map((goesOn, level) => {
        const isOwn = level === shown.length - 1
        return (
          <span key={level} aria-hidden className="relative w-7 shrink-0">
            {goesOn && <span className={cx(LINE, 'inset-y-0 left-3 border-l')} />}
            {isOwn && <span className={cx(LINE, 'top-0 right-0 left-3 h-5.5 border-b', !goesOn && 'border-l')} />}
          </span>
        )
      })}
      <span aria-hidden className="relative w-0 shrink-0">{hasInside && <span className={cx(LINE, 'top-8.5 bottom-0 left-3 border-l')} />}</span>
    </>
  )
}
