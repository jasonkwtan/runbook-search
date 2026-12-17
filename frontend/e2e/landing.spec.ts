import AxeBuilder from '@axe-core/playwright'
import { expect, test } from '@playwright/test'

test('the landing page reports health from the backend through Vite', async ({
  page,
}) => {
  const [health] = await Promise.all([
    page.waitForResponse('/api/health', { timeout: 10_000 }),
    page.goto('/'),
  ])

  expect(health.ok()).toBe(true)
  expect(await health.json()).toEqual({ status: 'UP' })
  await expect(page.getByRole('status')).toHaveText('Backend status: Up')
})

test('the landing page passes automated WCAG accessibility checks', async ({
  page,
}, testInfo) => {
  await page.goto('/')
  await expect(page.getByRole('main')).toBeVisible()

  const results = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze()
  await testInfo.attach('axe-violations', {
    body: JSON.stringify(results.violations, null, 2),
    contentType: 'application/json',
  })
  expect(results.violations).toEqual([])
})

test('submits a runbook and confirms revision 1', async ({ page }) => {
  await page.goto('/')
  await page.getByLabel('Title').fill('Index lag')
  await page.getByLabel('Runbook content').fill('Check consumer lag.')
  const response = page.waitForResponse(
    (candidate) =>
      new URL(candidate.url()).pathname === '/api/runbooks' &&
      candidate.request().method() === 'POST',
  )
  await page.getByRole('button', { name: 'Save runbook' }).click()
  const saved = await response
  expect(saved.status()).toBe(201)
  const { id, revision } = await saved.json()
  expect(revision).toBe(1)
  await expect(
    page.getByText(`Saved revision 1. Runbook ID ${id}.`),
  ).toBeVisible()
  await expect(page.getByLabel('Title')).toHaveValue('')
})
