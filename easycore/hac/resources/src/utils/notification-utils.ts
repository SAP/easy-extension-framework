/**
 * Notification utilities for consistent user notifications
 */

/**
 * Gets the HAC global API if available
 * HAC provides a global 'hac' object with 'hac.global' for notifications
 */
function getHacGlobal(): any {
  // Access hac from global scope (provided by HAC framework)
  // Use globalThis to safely access the global object in any environment
  const hacObj = (globalThis as any).hac;
  if (hacObj && hacObj.global) {
    return hacObj.global;
  }
  return null;
}

/**
 * Shows a success notification to the user
 */
export function notifySuccess(message: string): void {
  const hacGlobal = getHacGlobal();
  if (hacGlobal && typeof hacGlobal.notify === 'function') {
    hacGlobal.notify(message);
  }
  console.debug('[Notification]', message);
}

/**
 * Shows a notification for an API response, including event ID if present
 */
export function notifyResponse(response: any): void {
  const message = response.eventId ? `${response.message}. EventId: ${response.eventId}` : response.message;
  notifySuccess(message);
}

/**
 * Shows an error notification to the user
 */
export function notifyError(message: string): void {
  const hacGlobal = getHacGlobal();
  if (hacGlobal && typeof hacGlobal.error === 'function') {
    hacGlobal.error(message);
  }
  console.error('[Notification Error]', message);
}
