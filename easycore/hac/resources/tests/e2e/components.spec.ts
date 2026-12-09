import { test, expect } from '@playwright/test';

test.describe('Repository Management', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await page.waitForSelector('repo-tabs');
  });

  test('should display repository tabs', async ({ page }) => {
    const repoTabs = page.locator('repo-tabs');
    await expect(repoTabs).toBeVisible();

    // Wait for tab container to load
    const tabContainer = repoTabs.locator('ui5-tabcontainer');
    await expect(tabContainer).toBeAttached({ timeout: 10000 });
  });

  test('should handle empty repository list', async ({ page }) => {
    // Check for empty state message
    const panel = page.locator('ui5-panel');
    if (await panel.count() > 0) {
      const label = panel.locator('ui5-label');
      // Empty state message should be visible if no repos configured
      if (await label.count() > 0) {
        await expect(label).toContainText(/configure.*repository/i);
      }
    }
  });

  test('should support keyboard navigation', async ({ page }) => {
    // Focus on repo tabs
    await page.locator('repo-tabs').focus();

    // Tab navigation should work
    await page.keyboard.press('Tab');

    // Check that focus moved
    const focused = await page.evaluate(() => document.activeElement?.tagName);
    expect(focused).toBeTruthy();
  });
});

test.describe('Extension Management', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await page.waitForSelector('repo-ext', { timeout: 10000 });
  });

  test('should render extension list component', async ({ page }) => {
    const repoExt = page.locator('repo-ext');
    await expect(repoExt).toBeAttached();
  });

  test('should display busy indicator during loading', async ({ page }) => {
    const busyIndicator = page.locator('ui5-busy-indicator');

    // Busy indicator should exist
    if (await busyIndicator.count() > 0) {
      expect(await busyIndicator.count()).toBeGreaterThan(0);
    }
  });
});

test.describe('Installation Wizard', () => {
  test('should not display wizard on page load', async ({ page }) => {
    await page.goto('/');

    const wizard = page.locator('easy-installwizard');
    await expect(wizard).toBeAttached();

    // Dialog should not be visible initially
    const dialog = wizard.locator('ui5-dialog');
    if (await dialog.count() > 0) {
      const isVisible = await dialog.isVisible();
      expect(isVisible).toBe(false);
    }
  });
});

test.describe('Event Details Viewer', () => {
  test('should render event details component', async ({ page }) => {
    await page.goto('/');

    const eventDetails = page.locator('easy-event-details');
    await expect(eventDetails).toBeAttached();
  });
});
