import type { ReactNode } from 'react'

/** A row of large numbers above the graphs. */
export const Totals = ({ children }: { children: ReactNode }) => (
  <dl className="grid grid-cols-2 gap-x-6 gap-y-4 rounded-xl bg-primary px-5 py-4 shadow-xs ring-1 ring-secondary lg:grid-flow-col lg:grid-cols-none lg:auto-cols-fr">{children}</dl>
)

export const Total = ({ name, children }: { name: string; children: ReactNode }) => (
  <div>
    <dt className="text-sm text-tertiary">{name}</dt>
    <dd className="mt-1 text-display-xs font-semibold text-primary">{children}</dd>
  </div>
)
