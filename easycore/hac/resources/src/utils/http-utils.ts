/**
 * HTTP utility functions for making API requests with CSRF token support
 */

/**
 * Get CSRF headers from meta tags in the HTML
 * @returns Headers object with CSRF token
 */
export function getCSRFHeaders(): Headers {
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
  const csrf = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
  const headers = new Headers();
  if (csrfHeader && csrf) {
    headers.append(csrfHeader, csrf);
  }
  return headers;
}

/**
 * Get the application context path from the HTML
 * @returns Context path string
 */
export function getContextPath(): string {
  return document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath') || '';
}
