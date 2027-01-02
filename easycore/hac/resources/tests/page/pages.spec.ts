import { expect, test, type Page } from '@playwright/test';
import { extension, installed, openPage, repository } from './shop';

const shop = () => [
  repository([installed('points'), extension('gift')]),
  repository([extension('points', { name: 'Sample points', repoCode: 'samples' }), extension('hello', { repoCode: 'samples' })], { code: 'samples', name: 'Samples' }),
];
const details = (page: Page) => page.locator('.ext-detail-body');
const names = (page: Page) => page.locator('.ext-tile-name:visible');
const search = (page: Page) => page.locator('ui5-input.repo-ext-search:visible').locator('input');

test.describe('address', () => {
  test('shows the same after a reload, back, forward and in a copied link', async ({ page, context }) => {
    await openPage(page, shop(), {}, 'extensions/');
    await expect(names(page)).toHaveCount(4);
    await page.locator('.easy-repository-filter').selectOption('samples');
    await expect(names(page)).toHaveCount(2);
    await search(page).fill('hello');
    await search(page).press('Enter');
    await expect(names(page)).toHaveText(['Name of hello']);
    await names(page).first().click();
    await expect(details(page)).toBeVisible();
    await expect(page).toHaveTitle('Name of hello – Extensions – console');

    await page.reload();
    await expect(details(page)).toBeVisible();
    await page.goBack();
    await expect(details(page)).toBeHidden();
    await expect(names(page)).toHaveText(['Name of hello']);
    await page.goBack();
    await expect(names(page)).toHaveCount(2);
    await page.goBack();
    await expect(names(page)).toHaveCount(4);
    await page.goForward();
    await page.goForward();
    await page.goForward();
    await expect(details(page)).toBeVisible();

    const other = await context.newPage();
    await openPage(other, shop(), {}, `extensions/${new URL(page.url()).search}`);
    await expect(details(other)).toBeVisible();
    await expect(other.locator('.easy-repository-filter')).toHaveValue('samples');
  });

  test('closing the details changes the address', async ({ page }) => {
    await openPage(page, shop(), {}, 'extensions/?extension=samples%2Fpoints');
    await expect(page.locator('ui5-dialog[open]')).toContainText('Sample points');
    await page.keyboard.press('Escape');
    await expect(details(page)).toBeHidden();
    await expect(page).toHaveURL(/extensions\/$/);
  });

  test('opens the repository of the address, and writes the tab into it', async ({ page }) => {
    await openPage(page, shop(), {}, 'repositories/?repository=samples');
    await expect(names(page)).toHaveText(['Name of hello', 'Sample points']);
    await page.getByRole('tab', { name: 'Shop extensions' }).click();
    await expect(page).toHaveURL(/repository=shop$/);
    await page.goBack();
    await expect(names(page)).toHaveText(['Name of hello', 'Sample points']);
  });

  for (const [what, query, name] of [
    ['an extension', '?extension=shop%2Fgone', 'gone'],
    ['a repository', '?repository=old-shop', 'old-shop'],
    ['HTML', `?extension=shop%2F${encodeURIComponent('<img src=x onerror=alert(1)>')}`, '<img src=x onerror=alert(1)>'],
  ]) {
    for (const path of ['extensions', 'repositories']) {
      test(`says that ${what} is not there on the page ${path}`, async ({ page }) => {
        const dialogs: string[] = [];
        page.on('dialog', (dialog) => { dialogs.push(dialog.message()); dialog.dismiss(); });
        await openPage(page, shop(), {}, `${path}/${query}`);
        await expect(page.locator('.easy-missing')).toContainText(`${name} is not in this shop any more.`);
        await expect(page.locator('.easy-missing img')).toHaveCount(0);
        expect(dialogs).toEqual([]);
        await page.locator('.easy-missing a').click();
        await expect(names(page)).toHaveCount(4);
      });
    }
  }

  test('does not say that something is missing while the repositories are loading', async ({ page }) => {
    let answer = () => {};
    const wait = new Promise<void>((resolve) => (answer = resolve));
    await openPage(page, shop(), { '/repositories/list': async () => { await wait; return { json: shop() }; } }, 'extensions/?extension=shop%2Fpoints');
    await expect(page.locator('.easy-state')).toContainText('');
    await expect(page.locator('.easy-missing')).toHaveCount(0);
    answer();
    await expect(details(page)).toBeVisible();
  });

  test('an action goes to the repository of the extension', async ({ page }) => {
    const { sent } = await openPage(page, shop(), {}, 'extensions/?extension=samples%2Fpoints');
    await page.locator('ui5-dialog[open] ui5-button', { hasText: 'Install' }).click();
    await expect.poll(() => sent).toMatchObject([{ eventType: 'INSTALL_EXTENSION', repository: 'samples', extension: 'points' }]);
  });
});

for (const width of [320, 390, 720, 1280]) {
  for (const view of ['table', 'grid']) {
    test(`fits into ${width} pixels as ${view}`, async ({ page }) => {
      await page.setViewportSize({ width, height: 800 });
      await page.addInitScript((mode) => localStorage.setItem('easy.view', mode), view);
      const long = installed('long', { name: 'AnExtensionWithAVeryLongNameThatHasNoSpaceInIt', description: 'x'.repeat(200) });
      await openPage(page, [repository([long, extension('gift')]), ...shop().slice(1)], {}, 'extensions/');
      const fits = async () => {
        await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);
        const buttons = await page.locator('ui5-button:visible').evaluateAll((all) => all.map((button) => button.getBoundingClientRect()).map(({ left, right, height }) => ({ left, right, height })));
        expect(buttons.length).toBeGreaterThan(0);
        for (const { left, right, height } of buttons) {
          expect(left).toBeGreaterThanOrEqual(0);
          expect(right).toBeLessThanOrEqual(width);
          if (width < 800) expect(height).toBeGreaterThanOrEqual(44);
        }
      };
      await fits();
      await page.locator('.ext-row, .ext-tile').first().click();
      await expect(details(page)).toBeVisible();
      await fits();
      const box = await page.locator('ui5-dialog[open]').evaluate((dialog) => dialog.getBoundingClientRect().width);
      if (width < 800) expect(box).toBe(width);
      else expect(box).toBeLessThan(width);
      await page.goto(page.url().replace(/extensions\/.*/, 'repositories/'));
      await expect(page.locator('.repo-ext-container:visible')).toBeVisible();
      await fits();
    });
  }
}
