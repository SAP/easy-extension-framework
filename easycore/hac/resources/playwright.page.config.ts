import { defineConfig, devices } from '@playwright/test';

/** Tests of the built page (static/main.js) with the answers of the server given by each test. Run `npm run build` before. */
export default defineConfig({
  testDir: './tests/page',
  outputDir: './test-results/page',
  fullyParallel: true,
  forbidOnly: !!process.env['CI'],
  reporter: 'list',
  use: { ...devices['Desktop Chrome'], trace: 'retain-on-failure' },
});
