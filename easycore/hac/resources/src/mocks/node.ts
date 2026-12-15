/**
 * MSW Node Setup
 *
 * This file configures MSW to intercept requests in Node.js
 * for testing (Vitest, Jest, etc.)
 */

import { setupServer } from 'msw/node';
import { beforeAll, afterEach, afterAll } from 'vitest';
import { handlers } from './handlers';

// Create server instance for Node.js
export const server = setupServer(...handlers);

// Setup functions for tests
export function setupMocking() {
  // Start server before all tests
  beforeAll(() => {
    server.listen({
      onUnhandledRequest: 'warn',
    });
  });

  // Reset handlers after each test
  afterEach(() => {
    server.resetHandlers();
  });

  // Clean up after all tests
  afterAll(() => {
    server.close();
  });
}
