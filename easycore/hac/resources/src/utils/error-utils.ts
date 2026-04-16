/**
 * Error handling utilities for consistent error management across the application
 */

/**
 * Gets the HAC global API if available
 */
function getHacGlobal(): any {
  return typeof window !== 'undefined' && (window as any).hac?.global ? (window as any).hac.global : null;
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
  if (hacGlobal) {
    hacGlobal.error(errorMessage);
  }

  console.error(`[${context}] Error:`, error);

  return errorMessage;
}
