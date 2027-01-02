import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import type { Page, Route } from '@playwright/test';

const ORIGIN = 'http://shop.test';

/** What a server would answer. Without one, the connection is lost */
export type Answer = { status?: number; json: unknown } | 'lost';

export interface Shop {
  repositories: any[];
  /** The body of each request that starts an action */
  sent: any[];
  /** Answers for the requests whose path ends with the key, instead of the usual one */
  answers: Record<string, Answer | (() => Answer | Promise<Answer>)>;
}

export function extension(id: string, more: Record<string, unknown> = {}) {
  return {
    id,
    name: `Name of ${id}`,
    description: `What ${id} does`,
    version: { available: '1.1.0' },
    revision: { available: 'abc1234' },
    installed: false,
    installationNeeded: true,
    repoCode: 'shop',
    tags: [],
    authors: [],
    ...more,
  };
}

export const installed = (id: string, more: Record<string, unknown> = {}) =>
  extension(id, {
    installed: true,
    installationNeeded: false,
    version: { available: '1.1.0', installed: '1.1.0' },
    revision: { available: 'abc1234', installed: 'abc1234' },
    lastEventStatus: 'SUCCESS',
    progressPercentage: 100,
    ...more,
  });

export const repository = (extensions: any[], more: Record<string, unknown> = {}) => ({
  code: 'shop',
  name: 'Shop extensions',
  validated: true,
  lastUpdateStatus: 'SUCCESS',
  extensions,
  ...more,
});

export const plan = (more: Record<string, unknown> = {}) => ({ dependents: [], problems: [], nodes: 1, masterNodeGroup: null, uninstallScripts: [], ...more });

/** Opens the built page with an invented shop behind it. The address is what follows /easyhac/ */
export async function openPage(page: Page, repositories: any[], answers: Shop['answers'] = {}, address = 'repositories/'): Promise<Shop> {
  const shop: Shop = { repositories, sent: [], answers };
  await page.route(`${ORIGIN}/**`, (route) => answer(route, shop));
  await page.goto(`${ORIGIN}/easyhac/${address}`);
  return shop;
}

async function answer(route: Route, shop: Shop): Promise<void> {
  const request = route.request();
  const path = new URL(request.url()).pathname;
  const name = path.match(/^\/easyhac\/(extensions|repositories)\/$/)?.[1];
  if (name) {
    return route.fulfill({
      contentType: 'text/html',
      body: `<!DOCTYPE html><html lang="en"><head><title>console | Easy</title><meta name="viewport" content="width=device-width, initial-scale=1"><link rel="stylesheet" href="/static/styles.css"><link id="contextPathHolder" data-contextPath=""><script type="module" src="/static/main.js"></script></head><body><easy-hac page="${name}"></easy-hac></body></html>`,
    });
  }
  if (path.startsWith('/static/')) {
    try {
      const body = readFileSync(join(__dirname, '../../static', path.slice('/static/'.length)));
      return await route.fulfill({ body, contentType: path.endsWith('.css') ? 'text/css' : path.endsWith('.js') ? 'text/javascript' : 'image/png' });
    } catch {
      return route.fulfill({ status: 404 });
    }
  }
  if (path.endsWith('/installer/process')) shop.sent.push(request.postDataJSON());
  const key = Object.keys(shop.answers).find((end) => path.endsWith(end));
  let result: Answer = { json: defaultAnswer(path, shop) };
  if (key) {
    const given = shop.answers[key];
    result = typeof given === 'function' ? await given() : given;
  }
  return result === 'lost' ? route.abort('connectionrefused') : route.fulfill({ status: result.status ?? 200, json: result.json });
}

function defaultAnswer(path: string, shop: Shop): unknown {
  if (path.endsWith('/repositories/list')) return shop.repositories;
  const list = path.match(/repositories\/([^/]+)\/extensions$/);
  if (list) return shop.repositories.find(({ code }) => code === list[1])?.extensions ?? [];
  if (path.endsWith('/releases')) return ['v3', 'v2', 'v1'];
  if (path.endsWith('/plan')) return plan();
  if (path.endsWith('/installer/process')) return { success: true, eventId: 'event-1', message: 'Event for easy extension submitted.' };
  return [];
}
