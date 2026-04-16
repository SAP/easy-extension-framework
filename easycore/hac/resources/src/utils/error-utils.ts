/**
 * Error handling utilities for consistent error management across the application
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
 * Extracts error message from various error formats
 */
export function getErrorMessage(error: any, defaultMessage: string): string {
  return error?.response?.message || error?.message || defaultMessage;
}

/**
 * Handles API errors with consistent logging and user notification
 */
export function handleApiError(error: any, context: string, defaultMessage: string): string {
  const errorMessage = getErrorMessage(error, defaultMessage);

  const hacGlobal = getHacGlobal();
  if (hacGlobal && typeof hacGlobal.error === 'function') {
    hacGlobal.error(errorMessage);
  }

  console.error(`[${context}] Error:`, error);

  return errorMessage;
}
