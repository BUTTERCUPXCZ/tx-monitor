# @tx-monitor/react

Sends the errors of a React app (18 or newer) to TX Monitor and links them to the backend error behind
them. Built on OpenTelemetry; its browser packages are experimental, so their versions are pinned here.

## Connect an app

The desktop app shows one command that does steps 1 to 3. By hand:

1. Build this package once: `pnpm install && pnpm build`.
2. In your app: `pnpm add "file:/path/to/tx-monitor/packages/react"`.
3. Create `src/monitoring.ts`. The desktop app shows this step with your project key filled in.

   ```ts
   import { startMonitor } from '@tx-monitor/react'

   startMonitor({
     server: 'http://localhost:8090',
     projectKey: 'txm_…',
     app: 'my-app',
     version: '1.0.0',
     environment: 'local',
   })
   ```

4. Make `import './monitoring'` the first line of `src/main.tsx`.
5. Put `<ErrorBoundary fallback={<p>Something went wrong.</p>}>` around the app or a part of it.
   `fallback` can also be a function that receives `retry`.

After an update of this package, build it again, run `pnpm install` in your app, and start Vite once with
`pnpm exec vite --force`. Without `--force`, Vite keeps using its cached copy of the old version.

## What is sent

- Errors that nothing caught, and errors caught by `ErrorBoundary`.
- Errors you handle yourself, if you call `captureError(error)`. Libraries such as TanStack Query catch
  errors, so report them there: `new QueryClient({ queryCache: new QueryCache({ onError: captureError }) })`.
- With each error: the page, the React components (development builds only) and the last 20 steps
  (clicks, pages, requests).
- For the performance graphs: how long each page load and each request took, with its address (without
  query and IDs) and status. Turn this off with `performance: false`. A change of page inside the app,
  without a new load, is not measured yet.

At most 30 errors a minute are sent from one page.

## Link errors to a backend

Backends on the same address as the page are linked without any setting. For another address:

1. **First** allow the request header `traceparent` in the CORS settings of the backend. Without it the
   browser blocks the requests of your app.
2. Then add the backend: `backends: ['http://localhost:8080']`.

An error is linked when it is the failed request itself, carries its `response`, `request` or `cause`
(as axios and ky do), or is thrown within one second after a single failed request and before the next
click. When two requests fail together and the error does not say which one it is, it is not linked.

## Privacy

Typed text, request contents, address queries and address parts with digits are never recorded. The
error message is sent as it is and masked by the server before it is saved.

| `privacy` setting | Default | Meaning |
|---|---|---|
| `recordSteps` | `true` | Record the last clicks, pages and requests |
| `recordClickText` | `false` | Also record the text of clicked buttons and links, which can hold names |
| `ignoreErrors` | none | Do not send errors whose message contains one of these |
| `beforeSend` | none | Change an error before it is sent, or return `null` to drop it |

## Check

`pnpm typecheck && pnpm lint && pnpm test`
