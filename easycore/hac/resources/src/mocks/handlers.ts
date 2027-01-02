/**
 * MSW Request Handlers for Easy HAC API
 *
 * These handlers intercept HTTP requests and return mock responses
 * for local development and testing.
 */

import { http, HttpResponse, delay } from 'msw';
import { localRepoExtensions, remoteRepoExtensions } from './data/extensions';
import { allRepositories } from './data/repositories';
import { successEvent } from './data/events';

// Base URL - will be configured per environment
const BASE_URL = '/test-context';

// Simulate network delay (configurable)
const NETWORK_DELAY = 300; // ms

export const handlers = [
  // Health check endpoint
  http.get(`${BASE_URL}/easy/health`, async () => {
    await delay(100); // Fast response for health checks
    return HttpResponse.json({
      status: 'ok',
      message: 'Easy HAC Mock API is running',
      timestamp: new Date().toISOString(),
      version: '2604.0.0',
    });
  }),

  // Get all repositories (actual API path)
  http.get(`${BASE_URL}/easyhac/repositories/list`, async () => {
    await delay(NETWORK_DELAY);
    return HttpResponse.json(allRepositories);
  }),

  // Get extensions for a repository (actual API path)
  http.get(`${BASE_URL}/easyhac/repositories/:repoCode/extensions`, async ({ params }) => {
    await delay(NETWORK_DELAY);
    const { repoCode } = params;

    let extensions: typeof localRepoExtensions;
    if (repoCode === 'local') {
      extensions = localRepoExtensions;
    } else if (repoCode === 'default') {
      extensions = remoteRepoExtensions;
    } else {
      extensions = [];
    }

    console.debug(`[MSW Handler] Returning ${extensions.length} extensions for repo: ${repoCode}`);
    console.debug('[MSW Handler] First extension:', extensions[0]);

    return HttpResponse.json(extensions.map((extension) => ({
      ...extension,
      installationNeeded: !extension.orphaned && (!extension.installed || extension.revision?.installed !== extension.revision?.available),
    })));
  }),

  // Plan of an action for all extensions of a repository
  http.get(`${BASE_URL}/easyhac/repositories/:repoCode/plan`, async ({ params, request }) => {
    await delay(NETWORK_DELAY);
    const install = new URL(request.url).searchParams.get('eventType') === 'INSTALL_REPOSITORY';
    const extensions = (params['repoCode'] === 'local' ? localRepoExtensions : remoteRepoExtensions).filter((extension) => !!extension.installed !== install);
    return HttpResponse.json({
      extensions: extensions.map(({ id, name, version }) => ({ id, name, installedVersion: version?.installed, availableVersion: version?.available })),
      problems: [],
    });
  }),

  // Plan of a reload or an uninstallation of one extension
  http.get(`${BASE_URL}/easyhac/extensions/:extensionId/repository/:repoCode/plan`, async () => {
    await delay(NETWORK_DELAY);
    return HttpResponse.json({ dependents: [], problems: [], nodes: 2, masterNodeGroup: 'backoffice', uninstallScripts: [] });
  }),

  // Get an event by its id
  http.get(`${BASE_URL}/easyhac/event/:eventId`, async ({ params }) => {
    await delay(NETWORK_DELAY);
    return HttpResponse.json({ ...successEvent, eventId: params['eventId'], extensionId: undefined, type: 'INSTALL_REPOSITORY', progressPercentage: 100 });
  }),

  // Installer process endpoint (actual API path)
  http.post(`${BASE_URL}/easyhac/installer/process`, async ({ request }) => {
    await delay(NETWORK_DELAY);

    const body = (await request.json()) as any;
    const { eventType, repository, extension } = body;

    const eventId = `event-${Date.now()}`;

    return HttpResponse.json({
      success: true,
      eventId,
      message: `${eventType} started for ${extension || repository}`,
    });
  }),

  // Get event details (actual API path)
  http.get(`${BASE_URL}/easyhac/event/latest/extension/:extension/repository/:repository`, async ({ params }) => {
    await delay(NETWORK_DELAY);
    const { extension, repository } = params;

    return HttpResponse.json(successEvent);
  }),

  // Update repository (actual API path)
  http.post(`${BASE_URL}/easyhac/repositories/:repoCode/update`, async ({ params }) => {
    await delay(NETWORK_DELAY * 2); // Longer delay for "remote" operation
    const { repoCode } = params;

    const eventId = `event-repo-${Date.now()}`;

    return HttpResponse.json({
      success: true,
      eventId,
      message: `Repository ${repoCode} update started`,
    });
  }),

  // Error simulation endpoints (for testing error handling)
  http.get(`${BASE_URL}/easy/simulate/error`, async () => {
    await delay(NETWORK_DELAY);
    return new HttpResponse(
      JSON.stringify({
        message: 'Simulated server error',
        code: 'INTERNAL_ERROR',
        details: 'This is a mock error for testing error handling',
      }),
      { status: 500 }
    );
  }),

  http.get(`${BASE_URL}/easy/simulate/timeout`, async () => {
    await delay(30000); // 30 second delay to simulate timeout
    return HttpResponse.json({ message: 'This should timeout' });
  }),

  http.get(`${BASE_URL}/easy/simulate/unauthorized`, async () => {
    return new HttpResponse(
      JSON.stringify({
        message: 'Unauthorized',
        code: 'AUTH_ERROR',
      }),
      { status: 401 }
    );
  }),

  // Passthrough for external image requests (picsum.photos, etc.)
  http.get('https://picsum.photos/*', () => {
    // Let the request pass through to the actual service
    return undefined;
  }),
];
