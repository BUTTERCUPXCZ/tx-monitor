import { Card } from '@/components/app/Card'
import { Table } from '@/components/application/table/table'
import { formatCount } from '@/lib/format'
import { duration, percent, share } from '@/lib/performance'
import type { AiModel } from '@/lib/types'

export const ModelTable = ({ models }: { models: AiModel[] }) => (
  <Card title="Models" description="Those with the most tokens first">
    <div className="overflow-x-auto">
      <Table aria-label="AI models">
        <Table.Header>
          <Table.Head isRowHeader label="Model" className="w-full" />
          <Table.Head label="Calls" />
          <Table.Head label="Tokens sent" />
          <Table.Head label="Tokens received" />
          <Table.Head label="Typical" />
          <Table.Head label="Slow" />
          <Table.Head label="Failed" />
        </Table.Header>
        <Table.Body items={models}>
          {({ model, provider, numbers }) => (
            <Table.Row id={model} className="tabular-nums [&>td]:whitespace-nowrap">
              <Table.Cell>
                <span className="block font-medium text-primary">{model}</span>
                {provider}
              </Table.Cell>
              <Table.Cell>{formatCount(numbers.count)}</Table.Cell>
              <Table.Cell>{formatCount(numbers.inputTokens)}</Table.Cell>
              <Table.Cell>{formatCount(numbers.outputTokens)}</Table.Cell>
              <Table.Cell>{duration(numbers.typicalMs ?? 0)}</Table.Cell>
              <Table.Cell>{duration(numbers.slowMs ?? 0)}</Table.Cell>
              <Table.Cell>{percent(share(numbers.failed, numbers.count))}</Table.Cell>
            </Table.Row>
          )}
        </Table.Body>
      </Table>
    </div>
  </Card>
)
