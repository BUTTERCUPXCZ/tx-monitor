import type { ReactNode } from 'react'

/* Untitled UI's chart parts, adapted for Recharts 3: values come first and every line has its colour key. */

export interface ChartValue {
  name: string
  value: string
  color?: string
}

export const ChartTooltip = ({ title, values, children }: { title: string; values: ChartValue[]; children?: ReactNode }) => (
  <div className="flex flex-col gap-1 rounded-lg bg-primary-solid px-3 py-2 text-xs shadow-lg">
    <p className="text-tooltip-supporting-text">{title}</p>
    {values.map(({ name, value, color }) => (
      <p key={name} className="flex items-center gap-2 text-tooltip-supporting-text">
        {color && <span aria-hidden className="h-0.5 w-3 rounded-full" style={{ background: color }} />}
        <span className="font-semibold text-white tabular-nums">{value}</span>
        {name}
      </p>
    ))}
    {children}
  </div>
)

export const ChartLegend = ({ items }: { items: { name: string; color: string }[] }) => (
  <ul className="flex flex-wrap gap-x-4 gap-y-1">
    {items.map(({ name, color }) => (
      <li key={name} className="flex items-center gap-2 text-sm text-tertiary">
        <span aria-hidden className="h-0.5 w-4 rounded-full" style={{ background: color }} />
        {name}
      </li>
    ))}
  </ul>
)
