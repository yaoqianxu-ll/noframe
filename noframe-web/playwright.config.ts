import { defineConfig, devices } from '@playwright/test'

const webURL = process.env.E2E_WEB_URL || 'http://127.0.0.1:5173'
const adminURL = process.env.E2E_ADMIN_URL || 'http://127.0.0.1:5174'

export default defineConfig({
  testDir: './e2e',
  timeout: 45_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  retries: process.env.CI ? 1 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: [
    ['list'],
    ['html', { outputFolder: 'playwright-report', open: 'never' }],
  ],
  use: {
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'off',
  },
  projects: [
    {
      name: 'web',
      use: { ...devices['Desktop Chrome'], baseURL: webURL },
      testIgnore: /admin\.spec\.ts/,
    },
    {
      name: 'admin',
      use: { ...devices['Desktop Chrome'], baseURL: adminURL },
      testMatch: /admin\.spec\.ts/,
    },
  ],
})
