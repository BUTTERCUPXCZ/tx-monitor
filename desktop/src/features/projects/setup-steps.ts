import type { Platform } from '@/lib/types'

export interface SetupStep {
  title: string
  code: string
}

const environment = (server: string, key: string) =>
  `export OTEL_SERVICE_NAME=my-app
export OTEL_RESOURCE_ATTRIBUTES=deployment.environment.name=local,service.version=1.0.0
export OTEL_EXPORTER_OTLP_ENDPOINT=${server}
export OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf
export OTEL_EXPORTER_OTLP_HEADERS="x-tx-monitor-key=${key}"
export OTEL_METRICS_EXPORTER=otlp
export OTEL_METRIC_EXPORT_INTERVAL=2000   # 2 seconds, for Live graphs. Use 10000 once deployed
export OTEL_BSP_SCHEDULE_DELAY=1000
export OTEL_TRACES_SAMPLER=parentbased_always_on`

const STEPS: Record<Platform, (server: string, key: string) => SetupStep[]> = {
  REACT: (server, key) => [
    {
      title: 'Prepare our React package once, in the tx-monitor folder',
      code: 'cd packages/react && pnpm install && pnpm build',
    },
    {
      title: 'Add it to your app. Replace the path with your own tx-monitor folder',
      code: 'pnpm add "file:/path/to/tx-monitor/packages/react"',
    },
    {
      title: 'Create src/monitoring.ts',
      code: `import { startMonitor } from '@tx-monitor/react'

startMonitor({
  server: '${server}',
  projectKey: '${key}',
  app: 'my-app',
  version: '1.0.0',
  environment: 'local',
})`,
    },
    { title: 'Make this the first line of src/main.tsx', code: "import './monitoring'" },
    {
      title: 'Put the error boundary around your app, so one error does not empty the page',
      code: `import { ErrorBoundary } from '@tx-monitor/react'

<ErrorBoundary fallback={<p>Something went wrong. Please reload the page.</p>}>
  <App />
</ErrorBoundary>`,
    },
    {
      title: 'Optional: link errors to a backend on another address. First allow the header "traceparent" there',
      code: "backends: ['http://localhost:8080/'],   // add this line inside startMonitor",
    },
  ],
  SPRING_BOOT: (server, key) => [
    {
      title: 'Download the OpenTelemetry Java agent',
      code: 'curl -LO https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v2.34.0/opentelemetry-javaagent.jar',
    },
    { title: 'Set these values where the app starts', code: environment(server, key) },
    { title: 'Start the app with the agent', code: 'java -javaagent:opentelemetry-javaagent.jar -jar my-app.jar' },
    {
      title: 'Optional: link errors of a React app on another address. Add the header to your CORS settings',
      code: '.allowedHeaders("content-type", "authorization", "traceparent")',
    },
  ],
  FASTAPI: (server, key) => [
    {
      title: 'Install OpenTelemetry',
      code: 'uv add opentelemetry-distro==0.67b2 opentelemetry-exporter-otlp-proto-http==1.46.2 opentelemetry-instrumentation-fastapi==0.67b2 opentelemetry-instrumentation-logging==0.67b2 opentelemetry-instrumentation-system-metrics==0.67b2',
    },
    { title: 'Set these values where the app starts', code: environment(server, key) },
    { title: 'Start the app through OpenTelemetry', code: 'uv run opentelemetry-instrument uvicorn main:app' },
    {
      title: 'Optional: link errors of a React app on another address. Add the header to your CORSMiddleware',
      code: 'allow_headers=["content-type", "authorization", "traceparent"]',
    },
    {
      title: 'Optional: Python logs only warnings and errors at first. To also see info logs, add this to main.py',
      code: 'logging.basicConfig(level=logging.INFO)',
    },
    {
      title: 'Optional: if the app calls OpenAI, measure models, tokens and time. Prompts and answers are not saved',
      code: 'uv add opentelemetry-instrumentation-openai-v2',
    },
  ],
}

export const setupSteps = (platform: Platform, server: string, key: string) => STEPS[platform](server, key)
