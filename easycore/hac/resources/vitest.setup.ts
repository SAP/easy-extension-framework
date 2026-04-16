import '@testing-library/jest-dom';
import { afterEach, vi } from 'vitest';
import { cleanup } from '@testing-library/svelte';

// Cleanup after each test
afterEach(() => {
  cleanup();
});

const hac = {
  global: {
    notify: vi.fn(),
    error: vi.fn(),
  },
};

// Mock CSRF meta tags
const createMetaTag = (name: string, content: string) => {
  const meta = document.createElement('meta');
  meta.setAttribute('name', name);
  meta.setAttribute('content', content);
  return meta;
};

document.head.appendChild(createMetaTag('_csrf_header', 'X-CSRF-TOKEN'));
document.head.appendChild(createMetaTag('_csrf', 'test-csrf-token'));

// Mock context path
const contextPathDiv = document.createElement('div');
contextPathDiv.id = 'contextPathHolder';
contextPathDiv.setAttribute('data-contextPath', '/test-context');
document.body.appendChild(contextPathDiv);
