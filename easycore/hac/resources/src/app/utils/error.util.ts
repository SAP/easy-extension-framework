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
 * Error handling utilities for consistent error management across the application
 */
import { notifyError } from './notification.util';

/** No answer came: the request can have arrived or not */
export function isConnectionError(error: any): boolean {
  return error instanceof TypeError && !('status' in error);
}

/**
 * Extracts error message from various error formats
 */
export function getErrorMessage(error: any, defaultMessage: string): string {
  if (error?.response?.message) return error.response.message;
  if (error?.status) return `The server answered with an error (${error.status}).`;
  if (isConnectionError(error)) return 'The server could not be reached.';
  // A page instead of data, usually the one to sign in
  if (error instanceof SyntaxError) return 'The server gave no usable answer. You may be signed out. Load the page again.';
  return error?.message || defaultMessage;
}

/** Each reason that the server gives */
export function getErrorReasons(error: any, defaultMessage: string): string[] {
  const problems = error?.response?.problems;
  return Array.isArray(problems) && problems.length ? problems : [getErrorMessage(error, defaultMessage)];
}

/**
 * Handles API errors with consistent logging and user notification
 * @param key - What the error is about, so that a success can take it away. Without it, the context
 */
export function handleApiError(error: any, context: string, defaultMessage: string, key = context): string {
  const reasons = getErrorReasons(error, defaultMessage);
  notifyError(reasons, key);
  console.error(`[${context}] Error:`, error);
  return reasons.join(' ');
}
