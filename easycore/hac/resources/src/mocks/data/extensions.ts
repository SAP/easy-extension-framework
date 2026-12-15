/**
 * Mock data for extensions — covers every scenario needed for testing.
 *
 * Scenarios covered:
 *   Local repo:  not-installed, installed+up-to-date, installed+update-available
 *   Remote repo: not-installed, installed+up-to-date, installed+update-available
 *   Event status: CREATED, SUCCESS, RUNNING(0%), RUNNING(45%), RUNNING(100%), WARNING, FAILED, null
 *   Orphaned: orphaned+installed, orphaned+not-installed
 *   Configuration schema present
 *   Sparse extension (no thumbnail / description / authors / tags)
 */

import type { Extension } from '../../app/models';

export interface MockExtension extends Extension {}

// ---------------------------------------------------------------------------
// Local repo — not installed
// ---------------------------------------------------------------------------
export const demoExtension: MockExtension = {
  id: 'demo',
  code: 'demo',
  name: 'Demo Extension',
  version: { available: '1.0.0' },
  revision: { available: 'abc123def456' },
  repoCode: 'local',
  localRepo: true,
  installed: false,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/demo/200',
  description: 'A demo extension showcasing Easy HAC capabilities with sample configuration',
  lastEventStatus: 'FAILED',
  progressPercentage: '100',
  tags: ['demo', 'showcase'],
  authors: ['John Doe', 'Jane Smith'],
  configurationSchema: {
    type: 'object',
    title: 'Configuration Options',
    properties: {
      storeUid: { type: 'string', default: 'electronics', description: 'Store unique identifier' },
      storeName: { type: 'string', default: 'Electronics Store', description: 'Store display name' },
      enableFeatures: { type: 'boolean', default: true, description: 'Enable advanced features' },
    },
  },
};

// ---------------------------------------------------------------------------
// Local repo — not installed, no event status
// ---------------------------------------------------------------------------
export const easyRestExtension: MockExtension = {
  id: 'easyrest',
  code: 'easyrest',
  name: 'Easy REST API',
  version: { available: '2.1.0' },
  revision: { available: 'xyz789ghi012' },
  repoCode: 'local',
  localRepo: true,
  installed: false,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/easyrest/200',
  description: 'RESTful API extension providing easy-to-use endpoints for common operations',
  lastEventStatus: undefined,
  progressPercentage: '0',
  tags: ['api', 'rest'],
  authors: ['API Team'],
};

// ---------------------------------------------------------------------------
// Local repo — installed, WARNING event
// ---------------------------------------------------------------------------
export const flexibleSearchExtension: MockExtension = {
  id: 'flexiblesearch',
  code: 'flexiblesearch',
  name: 'Flexible Search',
  version: { available: '3.0.0', installed: '2.5.0' },
  revision: { available: 'new456xyz', installed: 'old123abc' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/flexiblesearch/200',
  description: 'Advanced search capabilities with flexible query builder and filtering',
  lastEventStatus: 'WARNING',
  progressPercentage: '100',
  tags: ['search', 'query'],
  authors: ['Search Team'],
};

// ---------------------------------------------------------------------------
// Local repo — installed + orphaned, SUCCESS event
// ---------------------------------------------------------------------------
export const helloWorldExtension: MockExtension = {
  id: 'helloworld',
  code: 'helloworld',
  name: 'Hello World',
  version: { available: '1.0.0', installed: '1.0.0' },
  revision: { available: 'hello123', installed: 'hello123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: true,
  thumbnail: 'https://picsum.photos/seed/helloworld/200',
  description: 'Simple hello world extension for testing',
  lastEventStatus: 'SUCCESS',
  progressPercentage: '100',
  tags: ['sample', 'test'],
  authors: ['Developer Team'],
};

// ---------------------------------------------------------------------------
// Local repo — installed, RUNNING at 45%  (unique id — was duplicating helloworld)
// ---------------------------------------------------------------------------
export const runningExtension: MockExtension = {
  id: 'running-ext',
  code: 'running-ext',
  name: 'Running Extension',
  version: { available: '1.0.0', installed: '1.0.0' },
  revision: { available: 'run123', installed: 'run123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/running/200',
  description: 'Extension currently being processed',
  lastEventStatus: 'RUNNING',
  progressPercentage: '45',
  tags: ['sample', 'test'],
  authors: ['Developer Team'],
};

// ---------------------------------------------------------------------------
// Local repo — installed, RUNNING at 0% (just started)
// ---------------------------------------------------------------------------
export const runningStartExtension: MockExtension = {
  id: 'running-start',
  code: 'running-start',
  name: 'Running Start Extension',
  version: { available: '2.0.0', installed: '1.0.0' },
  revision: { available: 'rs456', installed: 'rs123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/runningstart/200',
  description: 'Extension event just started',
  lastEventStatus: 'RUNNING',
  progressPercentage: '0',
  tags: ['test'],
  authors: ['Test Team'],
};

// ---------------------------------------------------------------------------
// Local repo — installed, RUNNING at 100% (finishing)
// ---------------------------------------------------------------------------
export const runningCompleteExtension: MockExtension = {
  id: 'running-complete',
  code: 'running-complete',
  name: 'Running Complete Extension',
  version: { available: '2.0.0', installed: '1.0.0' },
  revision: { available: 'rc456', installed: 'rc123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/runningcomplete/200',
  description: 'Extension event nearly complete',
  lastEventStatus: 'RUNNING',
  progressPercentage: '100',
  tags: ['test'],
  authors: ['Test Team'],
};

// ---------------------------------------------------------------------------
// Local repo — not installed + orphaned
// ---------------------------------------------------------------------------
export const orphanedNotInstalledExtension: MockExtension = {
  id: 'orphaned-uninstalled',
  code: 'orphaned-uninstalled',
  name: 'Orphaned Uninstalled',
  version: { available: '1.0.0' },
  revision: { available: 'orph123' },
  repoCode: 'local',
  localRepo: true,
  installed: false,
  orphaned: true,
  thumbnail: 'https://picsum.photos/seed/orphaned/200',
  description: 'Extension that is orphaned and not installed',
  lastEventStatus: undefined,
  progressPercentage: '0',
  tags: ['orphaned'],
  authors: ['Legacy Team'],
};

// ---------------------------------------------------------------------------
// Local repo — CREATED status (event just queued)
// ---------------------------------------------------------------------------
export const createdExtension: MockExtension = {
  id: 'created-ext',
  code: 'created-ext',
  name: 'Created Extension',
  version: { available: '1.0.0' },
  revision: { available: 'cr123' },
  repoCode: 'local',
  localRepo: true,
  installed: false,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/created/200',
  description: 'Extension with a CREATED event status',
  lastEventStatus: 'CREATED',
  progressPercentage: '0',
  tags: ['test'],
  authors: ['Test Team'],
};

// ---------------------------------------------------------------------------
// Sparse extension — no thumbnail, description, authors or tags
// ---------------------------------------------------------------------------
export const sparseExtension: MockExtension = {
  id: 'sparse-ext',
  code: 'sparse-ext',
  name: 'Sparse Extension',
  version: { available: '1.0.0' },
  revision: { available: 'sp123' },
  repoCode: 'local',
  localRepo: true,
  installed: false,
  orphaned: false,
  lastEventStatus: undefined,
  progressPercentage: '0',
};

// ---------------------------------------------------------------------------
// Remote repo — not installed, no event
// ---------------------------------------------------------------------------
export const coinExchangeExtension: MockExtension = {
  id: 'coin-exchange-rate',
  code: 'coin-exchange-rate',
  name: 'Coin Exchange Rate',
  version: { available: '2.0.0' },
  revision: { available: 'coin789' },
  repoCode: 'default',
  localRepo: false,
  installed: false,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/coin/200',
  description: 'Real-time currency exchange rate integration',
  lastEventStatus: undefined,
  progressPercentage: '0',
  tags: ['finance', 'currency'],
  authors: ['Finance Team'],
};

// ---------------------------------------------------------------------------
// Local repo — installed with update available (different revision)
// ---------------------------------------------------------------------------
export const localUpdateAvailableExtension: MockExtension = {
  id: 'local-update-available',
  code: 'local-update-available',
  name: 'Local Update Available',
  version: { available: '2.1.0', installed: '2.0.0' },
  revision: { available: 'new456', installed: 'old123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/localupdate/200',
  description: 'Local extension where a newer version is available in the repository',
  lastEventStatus: undefined,
  progressPercentage: '0',
  tags: ['update', 'local'],
  authors: ['Update Team'],
};

// ---------------------------------------------------------------------------
// Remote repo — installed with update available (different revision)
// ---------------------------------------------------------------------------
export const paymentGatewayExtension: MockExtension = {
  id: 'payment-gateway',
  code: 'payment-gateway',
  name: 'Payment Gateway',
  version: { available: '3.5.0', installed: '3.0.0' },
  revision: { available: 'pay456new', installed: 'pay123old' },
  repoCode: 'default',
  localRepo: false,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/payment/200',
  description: 'Multi-provider payment gateway integration',
  lastEventStatus: 'SUCCESS',
  progressPercentage: '100',
  tags: ['payment', 'integration'],
  authors: ['Payment Team'],
};

// ---------------------------------------------------------------------------
// Remote repo — installed and up-to-date (same revision)
// ---------------------------------------------------------------------------
export const upToDateRemoteExtension: MockExtension = {
  id: 'analytics-ext',
  code: 'analytics-ext',
  name: 'Analytics Extension',
  version: { available: '2.0.0', installed: '2.0.0' },
  revision: { available: 'ana123', installed: 'ana123' },
  repoCode: 'default',
  localRepo: false,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/analytics/200',
  description: 'Analytics and reporting extension — fully up to date',
  lastEventStatus: 'SUCCESS',
  progressPercentage: '100',
  tags: ['analytics'],
  authors: ['Analytics Team'],
};

// ---------------------------------------------------------------------------
// Generate test extensions (mix of statuses)
// ---------------------------------------------------------------------------
export const testExtensions: MockExtension[] = Array.from({ length: 10 }, (_, i) => ({
  id: `test${i + 1}`,
  code: `test${i + 1}`,
  name: `Test Extension ${i + 1}`,
  version: { available: '1.0.0', installed: '1.0.0' },
  revision: { available: 'test123', installed: 'test123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: i % 2 === 0,
  thumbnail: `https://picsum.photos/seed/test${i + 1}/200`,
  description: `Test extension ${i + 1} for development and testing purposes`,
  lastEventStatus: 'SUCCESS' as const,
  progressPercentage: '100',
  tags: ['test'],
  authors: ['Test Team'],
}));

export const localRepoExtensions: MockExtension[] = [
  demoExtension,
  easyRestExtension,
  flexibleSearchExtension,
  helloWorldExtension,
  runningExtension,
  runningStartExtension,
  runningCompleteExtension,
  orphanedNotInstalledExtension,
  createdExtension,
  sparseExtension,
  localUpdateAvailableExtension,
  ...testExtensions,
];

export const remoteRepoExtensions: MockExtension[] = [
  coinExchangeExtension,
  paymentGatewayExtension,
  upToDateRemoteExtension,
];
