/**
 * Notification utilities for consistent user notifications
 */

/**
 * Gets the HAC global API if available
 */
function getHacGlobal(): any {
  return typeof window !== 'undefined' && (window as any).hac?.global ? (window as any).hac.global : null;
}

/**
 * Shows a success notification to the user
 */
export function notifySuccess(message: string): void {
  const hacGlobal = getHacGlobal();
  if (hacGlobal) {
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
  if (hacGlobal) {
    hacGlobal.error(message);
  }
  console.error('[Notification Error]', message);
}
