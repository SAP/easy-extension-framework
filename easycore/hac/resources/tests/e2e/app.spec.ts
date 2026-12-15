import { test, expect } from '@playwright/test';

test.describe('Easy HAC Application', () => {
  test.beforeEach(async ({ page }) => {
    // Navigate to the application
    await page.goto('/');
  });

  test('should load the application', async ({ page }) => {
    // Check that the page title is set
    await expect(page).toHaveTitle(/Easy HAC|Hybris/i);

    // Verify main bundle loads
    const bundleScript = page.locator('script[src*="bundle.js"]');
    await expect(bundleScript).toBeAttached();
  });

  test('should render custom elements', async ({ page }) => {
    // Wait for custom elements to be defined
    await page.waitForFunction(() => {
      return (
        customElements.get('easy-hac') !== undefined &&
        customElements.get('repo-tabs') !== undefined
      );
    });

    // Check that custom elements are rendered
    const easyHac = page.locator('easy-hac');
    await expect(easyHac).toBeAttached();

    const repoTabs = page.locator('repo-tabs');
    await expect(repoTabs).toBeAttached();
  });

  test('should have CSRF meta tags', async ({ page }) => {
    // Verify CSRF protection is configured
    const csrfHeader = page.locator('meta[name="_csrf_header"]');
    const csrfToken = page.locator('meta[name="_csrf"]');

    await expect(csrfHeader).toBeAttached();
    await expect(csrfToken).toBeAttached();
  });

  test('should be accessible', async ({ page }) => {
    // Basic accessibility check
    await page.waitForLoadState('networkidle');

    // Check for proper HTML structure
    const main = page.locator('main, [role="main"], easy-hac');
    await expect(main).toBeAttached();

    // Verify no console errors
    const errors: string[] = [];
    page.on('console', (msg) => {
      if (msg.type() === 'error') {
        errors.push(msg.text());
      }
    });

    await page.reload();
    await page.waitForLoadState('networkidle');

    // Allow some errors but not critical ones
    const criticalErrors = errors.filter(
      (err) =>
        err.includes('Failed to load resource') || err.includes('Uncaught')
    );
    expect(criticalErrors).toHaveLength(0);
  });
});
