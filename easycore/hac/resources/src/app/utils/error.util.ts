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
  notifyError(errorMessage);
  console.error(`[${context}] Error:`, error);
  return errorMessage;
}
