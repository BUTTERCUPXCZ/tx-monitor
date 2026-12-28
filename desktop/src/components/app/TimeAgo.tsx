import { useNow } from '@/hooks/use-now'
import { fullTime, timeAgo } from '@/lib/format'

export const TimeAgo = ({ time }: { time: string }) => (
  <time dateTime={time} title={fullTime(time)} className="whitespace-nowrap">{timeAgo(time, useNow())}</time>
)
