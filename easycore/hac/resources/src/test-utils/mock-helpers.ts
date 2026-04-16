/**
 * Test utilities for creating mock objects and responses
 */
import { expect } from 'vitest';

/**
 * Creates mock Headers with CSRF token
 */
export function createMockHeaders(csrfToken = 'test-token', additionalHeaders?: Record<string, string>): Headers {
  const headers = new Headers();
  headers.append('X-CSRF-TOKEN', csrfToken);

  if (additionalHeaders) {
    Object.entries(additionalHeaders).forEach(([key, value]) => {
      headers.append(key, value);
    });
  }

  return headers;
}

/**
 * Creates a mock fetch response
 */
export function createMockFetchResponse(data: any, ok = true, status = 200) {
  return {
    ok,
    status,
    json: async () => data,
  };
}

/**
 * Creates a mock successful fetch response
 */
export function createMockSuccessResponse(data: any) {
  return createMockFetchResponse(data, true, 200);
}

/**
 * Creates a mock error fetch response
 */
export function createMockErrorResponse(data: any, status = 500) {
  return createMockFetchResponse(data, false, status);
}

/**
 * Expects an async function to reject with specific error properties
 */
export async function expectApiError(asyncFn: () => Promise<any>, expectedMessage: string, expectedStatus: number, expectedResponse?: any) {
  try {
    await asyncFn();
    throw new Error('Expected function to throw, but it did not');
  } catch (error: any) {
    if (error.message.includes('Expected function to throw')) {
      throw error;
    }
    if (expectedMessage) {
      expect(error.message).toBe(expectedMessage);
    }
    if (expectedStatus) {
      expect(error.status).toBe(expectedStatus);
    }
    if (expectedResponse) {
      expect(error.response).toEqual(expectedResponse);
    }
  }
}

/**
 * Validates that all values in an object are truthy and non-empty strings
 */
export function expectAllValuesNonEmpty(obj: Record<string, any>) {
  const values = Object.values(obj);
  values.forEach((value) => {
    expect(value).toBeTruthy();
    expect(typeof value === 'string' ? value.length : true).toBeGreaterThan(0);
  });
}
