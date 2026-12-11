import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  fullyParallel: false,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: process.env['E2E_OWNER_URL'] ?? 'http://localhost:4200',
    channel: 'chrome',
    headless: true,
    trace: 'on-first-retry',
  },
});
