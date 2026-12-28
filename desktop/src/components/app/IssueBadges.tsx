import { Badge, type BadgeColor } from '@/components/base/badges/badges'
import type { IssueStatus, LogLevel } from '@/lib/types'
import { STATUS_WORDS } from '@/lib/words'

const STATUS_COLORS: Record<IssueStatus, BadgeColor> = { OPEN: 'brand', RESOLVED: 'success', IGNORED: 'gray' }

const LEVEL: Record<LogLevel, { label: string; color: BadgeColor }> = {
  FATAL: { label: 'Fatal', color: 'error' },
  ERROR: { label: 'Error', color: 'error' },
  WARNING: { label: 'Warning', color: 'warning' },
  INFO: { label: 'Info', color: 'sky' },
  DEBUG: { label: 'Debug', color: 'gray' },
}

export const StatusBadge = ({ status }: { status: IssueStatus }) => <Badge color={STATUS_COLORS[status]}>{STATUS_WORDS[status].name}</Badge>

export const LevelBadge = ({ level }: { level: LogLevel }) => <Badge color={LEVEL[level].color}>{LEVEL[level].label}</Badge>
