/**
 * Test fixtures for mock data creation.
 * Provides helpers for every extension scenario used in unit tests.
 */
import type { Extension } from '../app/models/extension.model';

export function createMockExtension(overrides: Partial<Extension> = {}): Extension {
  const defaults: Extension = {
    code: 'test-extension',
    id: 'test-extension',
    name: 'Test Extension',
    description: 'A test extension',
    version: { installed: '1.0.0', available: '1.1.0' },
    revision: { installed: '1', available: '2' },
    installed: true,
    orphaned: false,
    localRepo: false,
    thumbnail: '/img/test.png',
    authors: ['Test Author'],
    tags: ['test'],
    configurationSchema: {},
    progressPercentage: '0',
    lastEventStatus: undefined,
    lastEventId: undefined,
  };
  return { ...defaults, ...overrides };
}

export function createMockExtensions(count: number, baseOverrides: Partial<Extension> = {}): Extension[] {
  return Array.from({ length: count }, (_, i) =>
    createMockExtension({
      ...baseOverrides,
      code: `test-extension-${i + 1}`,
      id: `test-extension-${i + 1}`,
      name: `Test Extension ${i + 1}`,
    })
  );
}

// ---------------------------------------------------------------------------
// Scenario-specific factory helpers
// ---------------------------------------------------------------------------

export const mockExtensions = {
  /** Local repo, not installed, no event */
  localNotInstalled: () => createMockExtension({
    id: 'local-not-installed', name: 'Local Not Installed',
    localRepo: true, installed: false, lastEventStatus: undefined,
  }),

  /** Local repo, installed, up-to-date (same revision) */
  localInstalledUpToDate: () => createMockExtension({
    id: 'local-installed-utd', name: 'Local Installed Up-to-date',
    localRepo: true, installed: true,
    version: { available: '1.0.0', installed: '1.0.0' },
    revision: { available: 'abc', installed: 'abc' },
    lastEventStatus: undefined,
  }),

  /** Local repo — installed with update available (different revision) */
  localUpdateAvailable: () => createMockExtension({
    id: 'local-update-avail', name: 'Local Update Available',
    localRepo: true, installed: true,
    version: { available: '2.1.0', installed: '2.0.0' },
    revision: { available: 'new456', installed: 'old123' },
    lastEventStatus: undefined,
  }),

  /** Remote repo, not installed */
  remoteNotInstalled: () => createMockExtension({
    id: 'remote-not-installed', name: 'Remote Not Installed',
    localRepo: false, installed: false, lastEventStatus: undefined,
  }),

  /** Remote repo, installed with update available */
  remoteUpdateAvailable: () => createMockExtension({
    id: 'remote-update', name: 'Remote Update Available',
    localRepo: false, installed: true,
    version: { available: '2.0.0', installed: '1.0.0' },
    revision: { available: 'new456', installed: 'old123' },
    lastEventStatus: undefined,
  }),

  /** Remote repo, installed and up-to-date (same revision — no update button) */
  remoteUpToDate: () => createMockExtension({
    id: 'remote-utd', name: 'Remote Up-to-date',
    localRepo: false, installed: true,
    version: { available: '2.0.0', installed: '2.0.0' },
    revision: { available: 'same123', installed: 'same123' },
    lastEventStatus: undefined,
  }),

  /** Orphaned + installed */
  orphanedInstalled: () => createMockExtension({
    id: 'orphaned-installed', name: 'Orphaned Installed',
    orphaned: true, installed: true, lastEventStatus: undefined,
  }),

  /** Orphaned + not installed */
  orphanedNotInstalled: () => createMockExtension({
    id: 'orphaned-not-installed', name: 'Orphaned Not Installed',
    orphaned: true, installed: false, lastEventStatus: undefined,
  }),

  /** Has configurationSchema (opens wizard on install) */
  withConfigSchema: () => createMockExtension({
    id: 'with-schema', name: 'Extension With Schema',
    installed: false,
    configurationSchema: { type: 'object', properties: { key: { type: 'string' } } },
  }),

  /** Sparse — no optional fields */
  sparse: () => createMockExtension({
    id: 'sparse', name: 'Sparse Extension',
    thumbnail: undefined, description: undefined, authors: undefined, tags: undefined,
    configurationSchema: undefined, lastEventStatus: undefined,
  }),

  // Event status scenarios
  eventCreated: () => createMockExtension({ id: 'ev-created', lastEventStatus: 'CREATED', progressPercentage: '0' }),
  eventSuccess: () => createMockExtension({ id: 'ev-success', lastEventStatus: 'SUCCESS', progressPercentage: '100' }),
  eventWarning: () => createMockExtension({ id: 'ev-warning', lastEventStatus: 'WARNING', progressPercentage: '100' }),
  eventFailed:  () => createMockExtension({ id: 'ev-failed',  lastEventStatus: 'FAILED',  progressPercentage: '100' }),
  eventRunning0:   () => createMockExtension({ id: 'ev-running-0',   lastEventStatus: 'RUNNING', progressPercentage: '0' }),
  eventRunning45:  () => createMockExtension({ id: 'ev-running-45',  lastEventStatus: 'RUNNING', progressPercentage: '45' }),
  eventRunning100: () => createMockExtension({ id: 'ev-running-100', lastEventStatus: 'RUNNING', progressPercentage: '100' }),
};
