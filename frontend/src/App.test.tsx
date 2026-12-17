import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import App from './App'

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

test('reports that the backend is up after a successful health response', async () => {
  vi.stubGlobal(
    'fetch',
    vi.fn(async (path: string) =>
      path === '/api/health'
        ? Response.json({ status: 'UP' })
        : new Response(null, { status: 403 }),
    ),
  )

  render(<App />)

  expect(screen.getByRole('heading', { level: 1 }).textContent).toBe(
    'Runbook Search',
  )
  expect(screen.getByRole('status').textContent).toBe(
    'Backend status: Checking…',
  )
  expect(await screen.findByText('Backend status: Up')).toBeTruthy()
})

test('reports that the backend is unavailable when the health request fails', async () => {
  vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new Error('Offline')))

  render(<App />)

  expect(await screen.findByText('Backend status: Unavailable')).toBeTruthy()
})
