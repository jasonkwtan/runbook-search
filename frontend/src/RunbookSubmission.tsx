import { type FormEvent, useEffect, useState } from 'react'

type SubmissionToken = { headerName: string; token: string }

export default function RunbookSubmission() {
  const [token, setToken] = useState<SubmissionToken>()
  const [saving, setSaving] = useState(false)
  const [message, setMessage] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    fetch('/api/runbooks/submission-token', { signal: controller.signal })
      .then(async (response) => {
        if (!response.ok) return
        const value: SubmissionToken = await response.json()
        if (!controller.signal.aborted && value.headerName && value.token) {
          setToken(value)
        }
      })
      .catch(() => {})
    return () => controller.abort()
  }, [])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!token || saving) return
    const form = event.currentTarget
    const fields = new FormData(form)
    const title = fields.get('title')
    const body = fields.get('body')
    if (
      typeof title !== 'string' ||
      !title.trim() ||
      typeof body !== 'string' ||
      !body.trim()
    ) {
      setMessage('Enter a title and runbook content.')
      return
    }

    setSaving(true)
    setMessage('')
    try {
      const response = await fetch('/api/runbooks', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          [token.headerName]: token.token,
        },
        body: JSON.stringify({ title: title.trim(), body }),
      })
      if (response.status === 403) {
        setMessage('The session expired. Copy your draft before refreshing.')
        return
      }
      if (!response.ok) throw new Error('Submission failed')
      const { id, revision } = await response.json()
      form.reset()
      setMessage(`Saved revision ${revision}. Runbook ID ${id}.`)
    } catch {
      setMessage('Could not confirm the save. Your draft is still here.')
    } finally {
      setSaving(false)
    }
  }

  if (!token) return null

  return (
    <section aria-labelledby="submission-heading">
      <h2 id="submission-heading">Submit a runbook</h2>
      <form
        className="runbook-form"
        onSubmit={(event) => void submit(event)}
        aria-busy={saving}
      >
        <fieldset disabled={saving}>
          <label htmlFor="runbook-title">Title</label>
          <input id="runbook-title" name="title" required maxLength={200} />
          <label htmlFor="runbook-body">Runbook content</label>
          <textarea
            id="runbook-body"
            name="body"
            required
            maxLength={50000}
            rows={7}
          />
          <button type="submit">{saving ? 'Saving…' : 'Save runbook'}</button>
        </fieldset>
      </form>
      {message && <output>{message}</output>}
    </section>
  )
}
