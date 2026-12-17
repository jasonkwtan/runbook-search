import { defineConfig, devices } from '@playwright/test'

export default defineConfig({
  testDir: './e2e',
  reporter: [['list'], ['html', { open: 'never' }]],
  forbidOnly: Boolean(process.env.CI),
  use: {
    baseURL: 'http://127.0.0.1:25174',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: [
    {
      command: '../backend/mvnw -f ../backend/pom.xml spring-boot:run',
      env: {
        SERVER_ADDRESS: '127.0.0.1',
        SPRING_PROFILES_ACTIVE: 'local-submission',
      },
      url: 'http://127.0.0.1:18080/api/health',
      timeout: 120_000,
      reuseExistingServer: false,
    },
    {
      command: 'npm run preview -- --host 127.0.0.1 --port 25174 --strictPort',
      url: 'http://127.0.0.1:25174',
    },
  ],
})
