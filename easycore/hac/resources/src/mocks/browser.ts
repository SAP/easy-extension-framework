/**
 * MSW Browser Setup
 *
 * This file configures MSW to intercept requests in the browser
 * for local development.
 */

import { setupWorker } from 'msw/browser';
import { handlers } from './handlers';

// Create service worker instance
export const worker = setupWorker(...handlers);

// Start the worker
export async function startMocking() {
  if (typeof window === 'undefined') {
    throw new Error('startMocking() can only be called in a browser environment');
  }

  return worker.start({
    onUnhandledRequest: 'warn', // Warn about unhandled requests
    serviceWorker: {
      url: '/mockServiceWorker.js', // Service worker at root for full scope
    },
  });
}

// Enable/disable logging
export function setMockLogging(enabled: boolean) {
  if (enabled) {
    console.debug('[MSW] Request logging enabled');
  }
}

// Helper to check if mocking is enabled
export function isMockingEnabled() {
  return localStorage.getItem('msw:enabled') === 'true';
}

// Helper to enable mocking
export function enableMocking() {
  localStorage.setItem('msw:enabled', 'true');
  console.debug('[MSW] Mocking enabled. Reload the page to activate.');
}

// Helper to disable mocking
export function disableMocking() {
  localStorage.removeItem('msw:enabled');
  console.debug('[MSW] Mocking disabled. Reload the page to deactivate.');
}

// Auto-start is disabled here to prevent duplicate calls
// The mock-init.js file handles the initialization instead
