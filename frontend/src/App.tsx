import { useEffect, useState } from 'react'
import RunbookSubmission from './RunbookSubmission'

function App() {
  const [backendStatus, setBackendStatus] = useState('Checking…')

  useEffect(() => {
    const controller = new AbortController()

    fetch('/api/health', { signal: controller.signal })
      .then(async (response) => {
        const health: unknown = response.ok ? await response.json() : null
        const up =
          typeof health === 'object' &&
          health !== null &&
          'status' in health &&
          health.status === 'UP'

        if (!controller.signal.aborted) {
          setBackendStatus(up ? 'Up' : 'Unavailable')
        }
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setBackendStatus('Unavailable')
        }
      })

    return () => controller.abort()
  }, [])

  return (
    <main>
      <h1>Runbook Search</h1>
      <p className="intro">
        Find guidance in your team’s runbooks and verify it against the exact
        revision.
      </p>
      <section aria-labelledby="service-heading">
        <h2 id="service-heading">Service status</h2>
        <output>Backend status: {backendStatus}</output>
      </section>
      <RunbookSubmission />
    </main>
  )
}

export default App
