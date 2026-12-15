/**
 * MSW Mock Setup - Main Entry Point
 *
 * Export all mocking utilities for easy importing
 */

// Browser setup
export { worker, startMocking, enableMocking, disableMocking, isMockingEnabled } from './browser';

// Node setup (for tests)
export { server, setupMocking } from './node';

// Handlers (can be used to add custom handlers)
export { handlers } from './handlers';

// Mock data (can be used in tests)
export * from './data/extensions';
export * from './data/repositories';
export * from './data/events';
