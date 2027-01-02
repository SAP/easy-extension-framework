/*
 * [y] hybris Platform
 *
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 *
 * This software is the confidential and proprietary information of SAP
 * ("Confidential Information"). You shall not disclose such Confidential
 * Information and shall use it only in accordance with the terms of the
 * license agreement you entered into with SAP.
 */

/**
 * Standalone mock API server for Easy HAC development.
 *
 * Mirrors all routes defined in src/mocks/handlers.ts.
 * Runs on port 4201 and is proxied by `ng serve --configuration=mock`
 * so that both the Angular app AND direct browser navigation return real JSON.
 *
 * Usage: node mock-api-server.mjs
 */

import { createServer } from 'node:http';
import { readFileSync, existsSync } from 'node:fs';
import { join, extname } from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = fileURLToPath(new URL('.', import.meta.url));

const STATIC_MIME = {
  '.css':  'text/css',
  '.js':   'application/javascript',
  '.png':  'image/png',
  '.jpg':  'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.gif':  'image/gif',
  '.svg':  'image/svg+xml',
  '.ico':  'image/x-icon',
  '.woff':  'font/woff',
  '.woff2': 'font/woff2',
  '.ttf':   'font/ttf',
};

const PORT = 4201;
const DELAY_MS = 300;

// ---------------------------------------------------------------------------
// Mock data (mirrors src/mocks/data/)
// ---------------------------------------------------------------------------

const repositories = [
  { code: 'local',   name: 'Local Repository',   url: 'file:///var/hybris/easy/local',           validated: true,  description: 'Local file system repository for development' },
  { code: 'default', name: 'Default Repository',  url: 'https://extensions.sap.com/repository',   validated: true,  description: 'Official SAP extensions repository', bulkOperationsEnabled: true },
  { code: 'test',    name: 'Test Repository',      url: 'https://test.extensions.local',           validated: false, description: 'Test repository for QA' },
];

const localExtensions = [
  { id: 'demo', code: 'demo', name: 'Demo Extension', version: { available: '1.0.0' }, revision: { available: 'abc123def456' }, repoCode: 'local', localRepo: true, installed: false, orphaned: false, description: 'A demo extension showcasing Easy HAC capabilities', lastEventStatus: 'FAILED', progressPercentage: '100', tags: ['demo', 'showcase'], authors: ['John Doe'] },
  { id: 'local-update-available', code: 'local-update-available', name: 'Local Update Available', version: { available: '2.1.0', installed: '2.0.0' }, revision: { available: 'new456', installed: 'old123' }, repoCode: 'local', localRepo: true, installed: true, orphaned: false, description: 'Local extension where a newer version is available in the repository', lastEventStatus: null, progressPercentage: '0', tags: ['update', 'local'], authors: ['Update Team'] },
  { id: 'easyrest', code: 'easyrest', name: 'Easy REST', version: { available: '2.1.0', installed: '2.0.0' }, revision: { available: 'rest456', installed: 'rest123' }, repoCode: 'local', localRepo: true, installed: true, orphaned: false, description: 'REST API extension for Easy HAC', lastEventStatus: 'SUCCESS', progressPercentage: '100', tags: ['api', 'rest'], authors: ['API Team'] },
  { id: 'flexiblesearch', code: 'flexiblesearch', name: 'Flexible Search', version: { available: '1.5.0', installed: '1.5.0' }, revision: { available: 'flex789', installed: 'flex789' }, repoCode: 'local', localRepo: true, installed: true, orphaned: false, description: 'Advanced flexible search capabilities', lastEventStatus: null, progressPercentage: '0', tags: ['search', 'query'], authors: ['Search Team'] },
  { id: 'helloworld', code: 'helloworld', name: 'Hello World', version: { available: '1.0.0', installed: '1.0.0' }, revision: { available: 'hello123', installed: 'hello123' }, repoCode: 'local', localRepo: true, installed: true, orphaned: false, description: 'Simple hello world extension for testing', lastEventStatus: 'RUNNING', progressPercentage: '45', tags: ['sample', 'test'], authors: ['Developer Team'] },
  ...Array.from({ length: 10 }, (_, i) => ({ id: `test${i + 1}`, code: `test${i + 1}`, name: `Test Extension ${i + 1}`, version: { available: '1.0.0', installed: '1.0.0' }, revision: { available: 'test123', installed: 'test123' }, repoCode: 'local', localRepo: true, installed: true, orphaned: i % 2 === 0, description: `Test extension ${i + 1}`, lastEventStatus: 'SUCCESS', progressPercentage: '100', tags: ['test'], authors: ['Test Team'] })),
];

const remoteExtensions = [
  { id: 'coin-exchange-rate', code: 'coin-exchange-rate', name: 'Coin Exchange Rate', version: { available: '2.0.0' }, revision: { available: 'coin789' }, repoCode: 'default', localRepo: false, installed: false, orphaned: false, description: 'Real-time currency exchange rate integration', lastEventStatus: null, progressPercentage: '0', tags: ['finance', 'currency'], authors: ['Finance Team'] },
  { id: 'payment-gateway',    code: 'payment-gateway',    name: 'Payment Gateway',    version: { available: '3.5.0', installed: '3.0.0' }, revision: { available: 'pay456new', installed: 'pay123old' }, repoCode: 'default', localRepo: false, installed: true, orphaned: false, description: 'Multi-provider payment gateway integration', lastEventStatus: 'SUCCESS', progressPercentage: '100', tags: ['payment', 'integration'], authors: ['Payment Team'] },
];

const successEvent = {
  eventId: 'event-success-001', extensionId: 'demo', repository: 'local', type: 'INSTALL_EXTENSION', status: 'SUCCESS',
  startedAt: '2026-04-16T10:00:00Z', finishedAt: '2026-04-16T10:05:00Z',
  clusterLogData: { ADMIN: [{ localEventId: 'local-event-001', nodeId: 'node-1', status: 'SUCCESS', taskLogs: { VALIDATION: { status: 'SUCCESS', logs: ['Validation completed'] }, EXTENSIONCOPY: { status: 'SUCCESS', logs: ['Files copied'] } } }] },
};

// Actions for all extensions of a repository. Each extension takes some seconds
const SECONDS_PER_EXTENSION = 3;
const operations = new Map();

function plannedExtensions(repoCode, eventType) {
  const extensions = repoCode === 'local' ? localExtensions : repoCode === 'default' ? remoteExtensions : [];
  const install = eventType === 'INSTALL_REPOSITORY';
  return extensions.filter(({ installed, revision }) => install ? !installed || revision.installed !== revision.available : installed);
}

function operationEvent(eventId) {
  const { repository, type, startedAt, extensions } = operations.get(eventId);
  const started = Math.floor((Date.now() - startedAt) / (SECONDS_PER_EXTENSION * 1000));
  const running = started < extensions.length;
  return {
    eventId, repository, type, status: running ? 'RUNNING' : 'SUCCESS', startedAt: new Date(startedAt).toISOString(),
    progressPercentage: running ? Math.floor(100 * started / extensions.length) : 100,
    extensionEvents: extensions.slice(0, started + 1).map(({ id }, i) => ({
      eventId: `${eventId}-${i}`, extensionId: id, type: type.replace('REPOSITORY', 'EXTENSION'), status: i < started ? 'SUCCESS' : 'RUNNING',
    })),
    clusterLogData: { ADMIN: [{ localEventId: `${eventId}-0`, nodeId: 'node-1', status: running ? 'RUNNING' : 'SUCCESS', taskLogs: { PROCESSEXTENSIONS: { status: running ? 'RUNNING' : 'SUCCESS', logs: ['Started to process the extensions'] } } }] },
  };
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

function delay(ms) {
  return new Promise(resolve => setTimeout(resolve, ms));
}

function json(res, status, data) {
  const body = JSON.stringify(data, null, 2);
  res.writeHead(status, {
    'Content-Type': 'application/json',
    'Content-Length': Buffer.byteLength(body),
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, X-CSRF-TOKEN',
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve) => {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', () => { try { resolve(JSON.parse(body || '{}')); } catch { resolve({}); } });
  });
}

// ---------------------------------------------------------------------------
// Router
// ---------------------------------------------------------------------------

async function handleRequest(req, res) {
  const url = new URL(req.url, `http://localhost:${PORT}`);
  const pathname = url.pathname;
  const path = pathname; // alias used by API route handlers below
  const method = req.method;

  // ------------------------------------------------------------------
  // Static file serving — handles /static/** requests
  // ------------------------------------------------------------------
  if (method === 'GET' && pathname.startsWith('/static/')) {
    const filePath = join(__dirname, pathname);
    if (existsSync(filePath)) {
      const content = readFileSync(filePath);
      const mime = STATIC_MIME[extname(filePath).toLowerCase()] ?? 'application/octet-stream';
      res.writeHead(200, { 'Content-Type': mime, 'Cache-Control': 'no-cache' });
      res.end(content);
    } else {
      res.writeHead(404);
      res.end(`Not found: ${pathname}`);
    }
    return;
  }

  console.log(`[Mock API] ${method} ${pathname}`);

  if (method === 'OPTIONS') {
    res.writeHead(204, { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Methods': 'GET, POST, OPTIONS', 'Access-Control-Allow-Headers': 'Content-Type, X-CSRF-TOKEN' });
    res.end();
    return;
  }

  // Health check
  if (method === 'GET' && path === '/test-context/easy/health') {
    await delay(100);
    return json(res, 200, { status: 'ok', message: 'Mock API running', timestamp: new Date().toISOString() });
  }

  // Repositories list
  if (method === 'GET' && path === '/test-context/easyhac/repositories/list') {
    await delay(DELAY_MS);
    return json(res, 200, repositories);
  }

  // Extensions for a repository
  const extMatch = path.match(/^\/test-context\/easyhac\/repositories\/([^/]+)\/extensions$/);
  if (method === 'GET' && extMatch) {
    await delay(DELAY_MS);
    const repoCode = extMatch[1];
    const extensions = repoCode === 'local' ? localExtensions : repoCode === 'default' ? remoteExtensions : [];
    return json(res, 200, extensions);
  }

  // Plan of an action for all extensions of a repository
  const planMatch = path.match(/^\/test-context\/easyhac\/repositories\/([^/]+)\/plan$/);
  if (method === 'GET' && planMatch) {
    await delay(DELAY_MS);
    const extensions = plannedExtensions(planMatch[1], url.searchParams.get('eventType'));
    return json(res, 200, { extensions: extensions.map(({ id, name, version }) => ({ id, name, installedVersion: version.installed, availableVersion: version.available })), problems: [] });
  }

  // Plan of a reload or an uninstallation of one extension
  const extensionPlanMatch = path.match(/^\/test-context\/easyhac\/extensions\/([^/]+)\/repository\/([^/]+)\/plan$/);
  if (method === 'GET' && extensionPlanMatch) {
    await delay(DELAY_MS);
    return json(res, 200, { dependents: [], problems: [], nodes: 2, masterNodeGroup: 'backoffice', uninstallScripts: [] });
  }

  // Repository update
  const updateMatch = path.match(/^\/test-context\/easyhac\/repositories\/([^/]+)\/update$/);
  if (method === 'POST' && updateMatch) {
    await delay(DELAY_MS * 2);
    return json(res, 200, { success: true, eventId: `event-repo-${Date.now()}`, message: `Repository ${updateMatch[1]} update started` });
  }

  // Installer process
  if (method === 'POST' && path === '/test-context/easyhac/installer/process') {
    await delay(DELAY_MS);
    const body = await readBody(req);
    if (['INSTALL_REPOSITORY', 'REINSTALL_REPOSITORY', 'UNINSTALL_REPOSITORY'].includes(body.eventType)) {
      const eventId = `event-all-${Date.now()}`;
      operations.set(eventId, { repository: body.repository, type: body.eventType, startedAt: Date.now(), extensions: plannedExtensions(body.repository, body.eventType) });
      return json(res, 200, { eventId, message: 'Event for all easy extensions of the repository submitted.' });
    }
    return json(res, 200, { success: true, eventId: `event-${Date.now()}`, message: `${body.eventType || 'Action'} started for ${body.extension || body.repository}` });
  }

  // Event details
  const eventMatch = path.match(/^\/test-context\/easyhac\/event\/latest\/extension\/([^/]+)\/repository\/([^/]+)$/);
  if (method === 'GET' && eventMatch) {
    await delay(DELAY_MS);
    return json(res, 200, successEvent);
  }

  // Event of an action for all extensions of a repository, or of one of its extensions
  const eventIdMatch = path.match(/^\/test-context\/easyhac\/event\/([^/]+)$/);
  if (method === 'GET' && eventIdMatch) {
    await delay(DELAY_MS);
    return json(res, 200, operations.has(eventIdMatch[1]) ? operationEvent(eventIdMatch[1]) : { ...successEvent, eventId: eventIdMatch[1] });
  }

  // Simulate error
  if (method === 'GET' && path === '/test-context/easy/simulate/error') {
    await delay(DELAY_MS);
    return json(res, 500, { message: 'Simulated server error', code: 'INTERNAL_ERROR' });
  }

  // Simulate unauthorized
  if (method === 'GET' && path === '/test-context/easy/simulate/unauthorized') {
    return json(res, 401, { message: 'Unauthorized', code: 'AUTH_ERROR' });
  }

  json(res, 404, { error: 'Not found', path });
}

// ---------------------------------------------------------------------------
// Start
// ---------------------------------------------------------------------------

const server = createServer(handleRequest);

server.on('error', (err) => {
  if (err.code === 'EADDRINUSE') {
    console.error(`[Mock API] Port ${PORT} is already in use. Kill the existing process with: kill $(lsof -ti:${PORT})`);
  } else {
    console.error('[Mock API] Server error:', err);
  }
  process.exit(1);
});

server.listen(PORT, () => {
  console.log(`[Mock API] Server running on http://localhost:${PORT}`);
  console.log(`[Mock API] Proxied via ng serve at http://localhost:4200/test-context/...`);
});

function shutdown() {
  server.close(() => process.exit(0));
}
process.on('SIGINT', shutdown);
process.on('SIGTERM', shutdown);
