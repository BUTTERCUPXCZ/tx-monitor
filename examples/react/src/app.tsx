import { ErrorBoundary } from '@tx-monitor/react'
import { useState } from 'react'

/** Each button fails on purpose, in the ways a real page does. */
function throwError() {
  const shipment: { items?: string[] } = {}
  shipment.items!.map((item) => item)
}

async function rejectPromise() {
  throw new RangeError('The weight is out of range')
}

async function callBackend(url: string) {
  const response = await fetch(url)
  if (!response.ok) throw new Error(`The request failed with status ${response.status}`)
}

function Total({ rates }: { rates?: number[] }) {
  return <p>Total: {rates!.length}</p>
}

function BrokenPart() {
  const [broken, setBroken] = useState(false)
  return broken ? <Total /> : <button onClick={() => setBroken(true)}>Break a part of the page</button>
}

export function App() {
  return (
    <main>
      <h1>TX Monitor sample</h1>
      <p>Each button causes a real error. Run scripts/recent-errors.sh to see it saved.</p>
      <button onClick={throwError}>Throw an error</button>
      <button onClick={() => void rejectPromise()}>Reject a promise</button>
      <button onClick={() => void callBackend('http://localhost:8181/quote')}>Fail in Spring Boot</button>
      <button onClick={() => void callBackend('http://localhost:8182/duty')}>Fail in FastAPI</button>
      <button onClick={() => void callBackend('http://localhost:8181/slow')}>Slow request to Spring Boot</button>
      <button onClick={() => void callBackend('http://localhost:8182/slow')}>Slow request to FastAPI</button>
      <button onClick={() => void callBackend('http://localhost:8182/assistant')}>Pretend AI call in FastAPI</button>
      <ErrorBoundary fallback={(retry) => <p>This part is broken. <button onClick={retry}>Try again</button></p>}>
        <BrokenPart />
      </ErrorBoundary>
    </main>
  )
}
