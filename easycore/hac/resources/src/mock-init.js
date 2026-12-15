/**
 * MSW Mock Initialization for Development
 *
 * This file is only used by index-mock.html for local development.
 * It should NOT be included in production JSP pages.
 */

// Check if mocking is enabled
const mockingEnabled = localStorage.getItem('msw:enabled') === 'true';

if (mockingEnabled) {
  // Dynamically import MSW browser setup
  import('./mocks/browser')
    .then(({ startMocking }) => {
      return startMocking();
    })
    .then(() => {
      console.debug('[MSW] 🔶 Mock Service Worker is running');
      console.debug('[MSW] Intercepting requests at /test-context/easyhac/*');
      console.debug('[MSW] To disable: call disableMocking() in console or click "Disable Mocking" button');
    })
    .catch((err) => {
      console.error('[MSW] Failed to initialize:', err);
      console.error('[MSW] Make sure mockServiceWorker.js exists in static/ directory');
    });
} else {
  console.debug('[MSW] Mock Service Worker is disabled');
  console.debug('[MSW] Click "Enable Mocking" button to activate');
}
