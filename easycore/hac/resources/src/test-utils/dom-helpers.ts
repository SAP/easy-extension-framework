/**
 * Test utilities for DOM manipulation and setup
 */

/**
 * Creates a meta tag element
 */
export function createMetaTag(name: string, content: string): HTMLMetaElement {
  const meta = document.createElement('meta');
  meta.setAttribute('name', name);
  meta.setAttribute('content', content);
  return meta;
}

/**
 * Sets up CSRF meta tags for testing
 */
export function setupCSRFMetaTags(header = 'X-CSRF-TOKEN', token = 'test-csrf-token'): () => void {
  const headerMeta = createMetaTag('_csrf_header', header);
  const tokenMeta = createMetaTag('_csrf', token);

  document.head.appendChild(headerMeta);
  document.head.appendChild(tokenMeta);

  // Return cleanup function
  return () => {
    headerMeta.remove();
    tokenMeta.remove();
  };
}

/**
 * Sets up context path element for testing
 */
export function setupContextPath(contextPath = '/test-context'): () => void {
  const contextPathDiv = document.createElement('div');
  contextPathDiv.id = 'contextPathHolder';
  contextPathDiv.setAttribute('data-contextPath', contextPath);
  document.body.appendChild(contextPathDiv);

  // Return cleanup function
  return () => {
    contextPathDiv.remove();
  };
}
