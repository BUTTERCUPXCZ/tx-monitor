import { Card } from '@/components/app/Card'
import { Table } from '@/components/application/table/table'
import { navigate } from '@/hooks/use-route'
import { formatCount } from '@/lib/format'
import { type AppStorage, fileSize } from '@/lib/storage'

const count = (rows: number | null) => (rows === null ? '–' : formatCount(rows))

export const AppStorageTable = ({ apps }: { apps: AppStorage[] }) => (
  <Card title="Which app takes the space" description="Sizes are estimates. Select an app to change what it saves" className="overflow-hidden">
    <div className="overflow-x-auto">
      <Table aria-label="Storage of each app" size="sm" onRowAction={(key) => navigate({ view: 'projects', id: Number(key) })}>
        <Table.Header>
          <Table.Head isRowHeader label="App" className="w-full" />
          <Table.Head label="Size" />
          <Table.Head label="Errors" />
          <Table.Head label="Requests" />
          <Table.Head label="Logs" />
          <Table.Head label="Measurements" />
        </Table.Header>
        <Table.Body>
          {apps.map((app) => (
            <Table.Row key={app.projectId} id={app.projectId} className="cursor-pointer tabular-nums [&>td]:whitespace-nowrap">
              <Table.Cell className="font-medium text-primary">{app.name}</Table.Cell>
              <Table.Cell className="font-medium text-primary">{fileSize(app.bytes)}</Table.Cell>
              <Table.Cell>{count(app.errors)}</Table.Cell>
              <Table.Cell>{count(app.requests)}</Table.Cell>
              <Table.Cell>{count(app.logs)}</Table.Cell>
              <Table.Cell>{count(app.metrics)}</Table.Cell>
            </Table.Row>
          ))}
        </Table.Body>
      </Table>
    </div>
  </Card>
)
