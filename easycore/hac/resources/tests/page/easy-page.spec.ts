import { expect, test, type Locator, type Page } from '@playwright/test';
import { extension, installed, openPage, plan, repository } from './shop';

const schema = {
  type: 'object',
  required: ['endpoint'],
  properties: {
    endpoint: { type: 'string', title: 'Endpoint' },
    size: { type: 'integer', title: 'Size', default: 5 },
    apiKey: { type: 'string', title: 'Key', format: 'password' },
  },
};

const button = (scope: Page | Locator, name: string | RegExp) => scope.locator('ui5-button:visible', { hasText: name });
const question = (page: Page) => page.locator('ui5-dialog.ext-question-dialog');
const wizard = (page: Page) => page.locator('#editor_holder');
const field = (page: Page, name: string) => page.locator(`#editor_holder [name="root[${name}]"]`);

async function openDetail(page: Page, name: string): Promise<void> {
  await page.getByText(name, { exact: true }).first().click();
  await expect(page.locator('.ext-detail-body')).toBeVisible();
}

async function openWizard(page: Page): Promise<void> {
  await openDetail(page, 'Name of tax');
  await button(page, /^\s*Install\s*$/).last().click();
  await button(page, /^\s*Next\s*$/).click();
  await expect(field(page, 'endpoint')).toBeVisible();
}

test.describe('wizard', () => {
  test('sends the settings as JSON text, closes and shows that it runs', async ({ page }) => {
    const shop = await openPage(page, [repository([extension('tax', { configurationSchema: schema })])]);
    await openWizard(page);
    await field(page, 'endpoint').fill('https://tax.example.com');
    shop.answers['/installer/process'] = () => {
      shop.repositories[0].extensions[0].lastEventStatus = 'RUNNING';
      return { json: { success: true, eventId: 'event-1', message: 'Install event for easy extension submitted.' } };
    };
    await page.locator('.easy-wizard-install').click();

    await expect(wizard(page)).toBeHidden();
    expect(shop.sent).toHaveLength(1);
    expect(shop.sent[0]).toMatchObject({ eventType: 'INSTALL_EXTENSION', repository: 'shop', extension: 'tax' });
    expect(JSON.parse(shop.sent[0].configuration)).toMatchObject({ endpoint: 'https://tax.example.com', size: 5 });
    await expect(page.locator('.easy-message--success')).toContainText('EventId: event-1');
  });

  test('shows the stored settings and keeps a stored secret', async ({ page }) => {
    const shop = await openPage(page, [repository([
      extension('tax', { configurationSchema: schema, installConfiguration: { endpoint: 'https://stored.example.com', size: 7 }, hiddenSettings: ['apiKey'] }),
    ])]);
    await openWizard(page);
    await expect(field(page, 'endpoint')).toHaveValue('https://stored.example.com');
    await expect(field(page, 'size')).toHaveValue('7');
    await expect(field(page, 'apiKey')).toHaveAttribute('placeholder', /Stored/);
    await page.locator('.easy-wizard-install').click();
    await expect(wizard(page)).toBeHidden();
    expect(shop.sent[0].keptSettings).toEqual(['apiKey']);
    expect(JSON.parse(shop.sent[0].configuration)).not.toHaveProperty('apiKey');
  });

  test('sends nothing without a required value', async ({ page }) => {
    const shop = await openPage(page, [repository([extension('tax', { configurationSchema: schema })])]);
    await openWizard(page);
    await page.locator('.easy-wizard-install').click();
    await expect(page.locator('.easy-wizard-problems[role=alert]')).toContainText('Enter a value for Endpoint.');
    await expect(field(page, 'endpoint')).toBeFocused();
    expect(shop.sent).toEqual([]);
  });

  test('stays open with the reasons of a refusal', async ({ page }) => {
    await openPage(page, [repository([extension('tax', { configurationSchema: schema })])], {
      '/installer/process': { status: 400, json: { message: 'One. Two.', problems: ['One.', 'Two.'] } },
    });
    await openWizard(page);
    await field(page, 'endpoint').fill('https://tax.example.com');
    await page.locator('.easy-wizard-install').click();
    await expect(page.locator('.easy-wizard-problems[role=alert] li')).toHaveText(['One.', 'Two.']);
    await expect(field(page, 'endpoint')).toHaveValue('https://tax.example.com');
  });
});

test.describe('questions', () => {
  test('uninstalls after the question, which has the focus on Cancel', async ({ page }) => {
    const shop = await openPage(page, [repository([installed('points')])], { '/points/repository/shop/plan': { json: plan({ nodes: 2, masterNodeGroup: 'backend' }) } });
    await openDetail(page, 'Name of points');
    await button(page, 'Uninstall').last().click();
    await expect(question(page)).toContainText('removed from all 2 nodes');
    await expect(page.locator('#ext-question-cancel')).toBeFocused();
    expect(shop.sent).toEqual([]);
    await page.locator('.ext-question-confirm').click();
    await expect(question(page).locator('.ext-question-body')).toBeHidden();
    expect(shop.sent).toMatchObject([{ eventType: 'UNINSTALL_EXTENSION', extension: 'points' }]);
  });

  test('does nothing after Escape', async ({ page }) => {
    const shop = await openPage(page, [repository([installed('points')])]);
    await openDetail(page, 'Name of points');
    await button(page, 'Uninstall').last().click();
    await expect(page.locator('#ext-question-cancel')).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(question(page).locator('.ext-question-body')).toBeHidden();
    await expect(page.locator('.ext-detail-body')).toBeVisible();
    expect(shop.sent).toEqual([]);
  });

  test('names what prevents an uninstallation and offers only to close', async ({ page }) => {
    await openPage(page, [repository([installed('points')])], {
      '/points/repository/shop/plan': { json: plan({ dependents: [{ id: 'mails', name: 'Mails', installedVersion: '1.0.1' }], problems: ['blocked'] }) },
    });
    await openDetail(page, 'Name of points');
    await button(page, 'Uninstall').last().click();
    await expect(question(page)).toContainText('Mails 1.0.1');
    await expect(page.locator('.ext-question-confirm')).toHaveCount(0);
  });

  test('reloads at once without dependents, and asks with them', async ({ page }) => {
    const shop = await openPage(page, [repository([installed('points')])]);
    await openDetail(page, 'Name of points');
    await button(page, 'Reload').last().click();
    await expect.poll(() => shop.sent.length).toBe(1);

    shop.answers['/plan'] = { json: plan({ dependents: [{ id: 'mails', name: 'Mails' }] }) };
    await button(page, 'Reload').last().click();
    await expect(page.locator('.ext-question-confirm')).toContainText('Reload 2 extensions');
    expect(shop.sent).toHaveLength(1);
  });

  test('a user who may only look gets no action', async ({ page }) => {
    await openPage(page, [repository([installed('points')], { readOnly: true, bulkOperationsEnabled: true })]);
    await expect(page.locator('.easy-read-only')).toContainText('hac_console_easy_admin');
    await openDetail(page, 'Name of points');
    for (const name of ['Uninstall', 'Reload', 'Update', 'Install']) await expect(button(page, name)).toHaveCount(0);
    await expect(page.locator('.ext-detail-read-only')).toBeVisible();
  });
});

test.describe('states', () => {
  test('loads, then fails, then works after another try', async ({ page }) => {
    let fail = true;
    let release = () => {};
    const waiting = new Promise<void>((resolve) => (release = resolve));
    const shop = await openPage(page, [], {
      '/repositories/list': async () => {
        await waiting;
        return fail ? { status: 500, json: { message: 'The database is not available.' } } : { json: [repository([installed('points')])] };
      },
    });
    shop.repositories = [repository([installed('points')])];
    await expect(page.locator('.easy-state ui5-busy-indicator')).toBeVisible();
    await expect(page.getByText('Connect your first repository')).toHaveCount(0);
    release();
    await expect(page.locator('.easy-state [role=alert]')).toContainText('The database is not available.');
    fail = false;
    await button(page, 'Try again').click();
    await expect(page.getByText('Name of points').first()).toBeVisible();
  });

  test('says how to begin only when there is no repository', async ({ page }) => {
    await openPage(page, []);
    await expect(page.getByText('Connect your first repository')).toBeVisible();
  });

  test('shows a failed update above the list', async ({ page }) => {
    await openPage(page, [repository([installed('points')], { lastUpdateStatus: 'FAILED', lastUpdateEventId: 'event-7', lastUpdateTime: '2027-01-02T09:00:00Z' })]);
    await expect(page.locator('.repo-ext-update-failed')).toContainText('The last update of Shop extensions failed');
    await expect(page.getByText('Name of points').first()).toBeVisible();
  });

  test('says that nothing matches, and clears the search', async ({ page }) => {
    await openPage(page, [repository([installed('points')])]);
    await expect(page.getByText('Name of points').first()).toBeVisible();
    await page.locator('ui5-input input').first().fill('zzzz');
    await page.keyboard.press('Enter');
    await expect(page.getByText('No extension matches "zzzz"')).toBeVisible();
    await button(page, 'Clear the search').click();
    await expect(page.getByText('Name of points').first()).toBeVisible();
  });

  test('keeps an error on the screen until it is closed', async ({ page }) => {
    await page.clock.install();
    const shop = await openPage(page, [repository([extension('points')])], { '/installer/process': { status: 500, json: { message: 'The node has no space left.' } } });
    await openDetail(page, 'Name of points');
    await button(page, /^\s*Install\s*$/).last().click();
    const error = page.locator('.easy-message--error');
    await expect(error).toHaveText(/The node has no space left\./);
    await page.clock.runFor(120_000);
    await expect(error).toBeVisible();
    await error.locator('ui5-button').click();
    await expect(error).toHaveCount(0);
    expect(shop.sent).toHaveLength(1);
  });
});
