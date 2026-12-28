import { type ReactNode, useEffect, useRef, useState } from 'react'
import { cx } from '@/utils/cx'

/** Sideways scrolling for wide tables and charts. Reachable by keyboard, but only while there is something to scroll. */
export function ScrollArea({ label, className, children }: { label: string; className?: string; children: ReactNode }) {
  const ref = useRef<HTMLDivElement>(null)
  const [scrolls, setScrolls] = useState(false)
  useEffect(() => {
    const el = ref.current
    if (!el) return
    const observer = new ResizeObserver(() => setScrolls(el.scrollWidth > el.clientWidth))
    observer.observe(el)
    return () => observer.disconnect()
  }, [])
  return (
    <div
      ref={ref}
      {...(scrolls && { role: 'region', tabIndex: 0, 'aria-label': `${label}, scrolls sideways` })}
      className={cx('overflow-x-auto outline-focus-ring focus-visible:outline-2 focus-visible:-outline-offset-2', className)}
    >
      {children}
    </div>
  )
}
