/*
 * [y] hybris Platform
 *
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 *
 * This software is the confidential and proprietary information of SAP
 * ("Confidential Information"). You shall not disclose such Confidential
 * Information and shall use it only in accordance with the terms of the
 * license agreement you entered into with SAP.
 */

import { describe, it, expect, afterEach } from 'vitest';
import { getCSRFHeaders, getContextPath } from './http.util';
import { setupCSRFMetaTags, setupContextPath } from '../../test-utils';

describe('http.util', () => {
  describe('getCSRFHeaders', () => {
    let cleanupCSRF: (() => void) | undefined;

    afterEach(() => {
      cleanupCSRF?.();
    });

    it('should extract CSRF headers from meta tags', () => {
      const headers = getCSRFHeaders();

      expect(headers.get('X-CSRF-TOKEN')).toBe('test-csrf-token');
    });

    it('should return empty headers when meta tags are missing', () => {
      // Remove meta tags
      const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
      const csrfMeta = document.querySelector('meta[name="_csrf"]');
      csrfHeaderMeta?.remove();
      csrfMeta?.remove();

      const headers = getCSRFHeaders();

      expect(headers.get('X-CSRF-TOKEN')).toBeNull();

      // Restore meta tags for other tests
      cleanupCSRF = setupCSRFMetaTags();
    });

    it('should return Headers instance', () => {
      const headers = getCSRFHeaders();

      expect(headers).toBeInstanceOf(Headers);
    });
  });

  describe('getContextPath', () => {
    let cleanupContext: (() => void) | undefined;

    afterEach(() => {
      cleanupContext?.();
    });

    it('should extract context path from data attribute', () => {
      const contextPath = getContextPath();

      expect(contextPath).toBe('/test-context');
    });

    it('should return empty string when element is missing', () => {
      const element = document.getElementById('contextPathHolder');
      element?.remove();

      const contextPath = getContextPath();

      expect(contextPath).toBe('');

      // Restore element
      cleanupContext = setupContextPath();
    });

    it('should return empty string when data attribute is missing', () => {
      const element = document.getElementById('contextPathHolder');
      element?.removeAttribute('data-contextPath');

      const contextPath = getContextPath();

      expect(contextPath).toBe('');

      // Restore attribute
      element?.setAttribute('data-contextPath', '/test-context');
    });
  });
});
