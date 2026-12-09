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
