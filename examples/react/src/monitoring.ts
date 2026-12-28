import { startMonitor } from '@tx-monitor/react'

declare const __TXM_KEY__: string

startMonitor({
  server: 'http://localhost:8090',
  projectKey: __TXM_KEY__,
  app: 'sample-react',
  version: '0.1.0',
  environment: 'local',
  backends: ['http://localhost:8181/', 'http://localhost:8182/'],
  privacy: { recordClickText: true },
})
