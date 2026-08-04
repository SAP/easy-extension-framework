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

import { setupZoneTestEnv } from 'jest-preset-angular/setup-env/zone';
setupZoneTestEnv();

// Mock CSRF meta tags
const createMetaTag = (name: string, content: string): HTMLMetaElement => {
  const meta = document.createElement('meta');
  meta.setAttribute('name', name);
  meta.setAttribute('content', content);
  return meta;
};

document.head.appendChild(createMetaTag('_csrf_header', 'X-CSRF-TOKEN'));
document.head.appendChild(createMetaTag('_csrf', 'test-csrf-token'));

// Mock context path holder
const contextPathDiv = document.createElement('div');
contextPathDiv.id = 'contextPathHolder';
contextPathDiv.setAttribute('data-contextPath', '/test-context');
document.body.appendChild(contextPathDiv);

// Silence console.debug noise in test output
jest.spyOn(console, 'debug').mockImplementation(() => {});

// ResizeObserver is not implemented in jsdom; provide a no-op stub so
// components that use it (ExtensionListComponent, ExtensionGridComponent)
// can be instantiated in tests without crashing.
(globalThis as any).ResizeObserver = class ResizeObserver {
  observe()    { /* no-op */ }
  disconnect() { /* no-op */ }
};
