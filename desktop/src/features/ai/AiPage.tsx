import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Stars01 } from '@untitledui/icons'
import { Choice } from '@/components/app/Choice'
import { ChoiceSelect } from '@/components/app/ChoiceSelect'
import { EmptyNote, ErrorNote, Loading } from '@/components/app/Notice'
import { PageHeader } from '@/components/app/PageHeader'
import { Total, Totals } from '@/components/app/Totals'
import { api } from '@/lib/api'
import type { AiChoice } from '@/lib/ai'
import { formatCount } from '@/lib/format'
import { duration, percent, type Range, RANGE_WORDS, share } from '@/lib/performance'
import { RELOAD_MS } from '@/lib/reload'
import { cx } from '@/utils/cx'
import { AiGraphs } from './AiGraphs'
import { ModelTable } from './ModelTable'

const ALL = 'all'

interface Props {
  choice: AiChoice
  onChoiceChange: (choice: AiChoice) => void
}

export default function AiPage({ choice, onChoiceChange }: Props) {
  const { projectId, range } = choice
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects })
  const ai = useQuery({
    queryKey: ['ai', projectId, range],
    queryFn: () => api.ai(projectId, range),
    refetchInterval: RELOAD_MS,
    placeholderData: keepPreviousData,
  })
  const total = ai.data?.total
  return (
    <>
      <PageHeader title="AI" description="How often your apps call AI models, how many tokens they use, how fast they answer and how often they fail" />
      <div className="flex flex-wrap items-center gap-3">
        <ChoiceSelect
          label="App"
          className="w-56"
          value={projectId === null ? ALL : String(projectId)}
          choices={[{ value: ALL, label: 'All apps' }, ...(projects.data ?? []).map(({ id, name }) => ({ value: String(id), label: name }))]}
          onChange={(id) => onChoiceChange({ ...choice, projectId: id === ALL ? null : Number(id) })}
        />
        <Choice<Range>
          label="Period"
          value={range}
          choices={{ HOUR: '1 hour', DAY: '24 hours', WEEK: '7 days' }}
          onChange={(next) => onChoiceChange({ ...choice, range: next })}
        />
      </div>
      {ai.error && <ErrorNote error={ai.error} onRetry={() => void ai.refetch()} />}
      {ai.isPending && <Loading>Loading the graphs…</Loading>}
      {total?.count === 0 && (
        <EmptyNote icon={Stars01} title={`No AI calls in the ${RANGE_WORDS[range]}`}>
          Calls appear here when an app measures its AI library with OpenTelemetry. The setup steps of a FastAPI project show how. Prompts and answers are never saved.
        </EmptyNote>
      )}
      {ai.data && total && total.count > 0 && (
        <div className={cx('flex flex-col gap-4', ai.isPlaceholderData && 'opacity-60')}>
          <Totals>
            <Total name="Calls">{formatCount(total.count)}</Total>
            <Total name="Tokens">{formatCount(total.inputTokens + total.outputTokens)}</Total>
            <Total name="Typical time">{duration(total.typicalMs ?? 0)}</Total>
            <Total name="Failed">{percent(share(total.failed, total.count))}</Total>
          </Totals>
          <ModelTable models={ai.data.models} />
          <AiGraphs data={ai.data} range={range} />
        </div>
      )}
    </>
  )
}
