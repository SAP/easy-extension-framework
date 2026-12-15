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

import { getCSRFHeaders, getContextPath } from './http.util';

describe('http.util', () => {
  describe('getCSRFHeaders', () => {
    it('should extract the CSRF token from meta tags', () => {
      const headers = getCSRFHeaders();
      expect(headers.get('X-CSRF-TOKEN')).toBe('test-csrf-token');
    });

    it('should return a Headers instance', () => {
      expect(getCSRFHeaders()).toBeInstanceOf(Headers);
    });

    it('should return empty headers when meta tags are absent', () => {
      const headerMeta = document.querySelector('meta[name="_csrf_header"]');
      const tokenMeta = document.querySelector('meta[name="_csrf"]');
      headerMeta?.remove();
      tokenMeta?.remove();

      const headers = getCSRFHeaders();
      expect(headers.get('X-CSRF-TOKEN')).toBeNull();

      // Restore for subsequent tests
      const h = document.createElement('meta');
      h.setAttribute('name', '_csrf_header');
      h.setAttribute('content', 'X-CSRF-TOKEN');
      document.head.appendChild(h);
      const t = document.createElement('meta');
      t.setAttribute('name', '_csrf');
      t.setAttribute('content', 'test-csrf-token');
      document.head.appendChild(t);
    });
  });

  describe('getContextPath', () => {
    it('should extract the context path from the DOM element', () => {
      expect(getContextPath()).toBe('/test-context');
    });

    it('should return an empty string when the element is missing', () => {
      const el = document.getElementById('contextPathHolder');
      el?.remove();

      expect(getContextPath()).toBe('');

      // Restore
      const div = document.createElement('div');
      div.id = 'contextPathHolder';
      div.setAttribute('data-contextPath', '/test-context');
      document.body.appendChild(div);
    });
  });
});
