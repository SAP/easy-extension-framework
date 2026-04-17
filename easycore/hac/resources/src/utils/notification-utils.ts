/**
 * Notification utilities for consistent user notifications
 */

// Declare hac as a global variable (defined by HAC's global.js)
declare const hac: any;

/**
 * Gets the HAC global API if available
 */
function getHacGlobal(): any {
  try {
    // Access hac directly as a global variable
    if (typeof hac !== 'undefined' && hac.global) {
      return hac.global;
    }
    return null;
  } catch (e) {
    console.error('[Notification] Error accessing hac.global:', e);
    return null;
  }
}

/**
 * Shows a success notification to the user
 */
export function notifySuccess(message: string): void {
  console.debug('[Notification]', message);

  try {
    const hacGlobal = getHacGlobal();
    if (hacGlobal && typeof hacGlobal.notify === 'function') {
      hacGlobal.notify(message);
    }
  } catch (e) {
    console.error('[Notification] Error in notifySuccess:', e);
  }
}

/**
 * Shows a notification for an API response, including event ID if present
 */
export function notifyResponse(response: any): void {
  try {
    const message = response.eventId ? `${response.message}. EventId: ${response.eventId}` : response.message;
    notifySuccess(message);
  } catch (e) {
    console.error('[Notification] Error in notifyResponse:', e);
  }
}

/**
 * Shows an error notification to the user
 */
export function notifyError(message: string): void {
  console.error('[Notification Error]', message);

  try {
    const hacGlobal = getHacGlobal();
    if (hacGlobal && typeof hacGlobal.error === 'function') {
      hacGlobal.error(message);
    }
  } catch (e) {
    console.error('[Notification] Error in notifyError:', e);
  }
}
