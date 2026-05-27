/**
 * Test fixtures for mock data creation
 */
import type { Extension } from '../app/models/extension.model';

/**
 * Creates a mock extension object with default values
 */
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

/**
 * Creates multiple mock extensions with variations
 */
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
