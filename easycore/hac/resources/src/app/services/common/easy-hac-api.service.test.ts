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

import { describe, it, expect, beforeEach, vi } from 'vitest';
import { EasyHacApiService } from './easy-hac-api.service';
import {
  createMockHeaders,
  createMockSuccessResponse,
  createMockErrorResponse,
  expectApiError,
} from '../../../test-utils';

vi.mock('@angular/core', () => ({
  Injectable: () => () => {},
  inject: vi.fn(),
}));

describe('EasyHacApiService', () => {
  let service: EasyHacApiService;
  let mockFetch: any;

  beforeEach(() => {
    service = new EasyHacApiService();
    mockFetch = vi.fn();
    globalThis.fetch = mockFetch;
  });

  describe('get', () => {
    it('should make a GET request with provided headers', async () => {
      const mockResponse = { data: 'test' };
      mockFetch.mockResolvedValue(createMockSuccessResponse(mockResponse));

      const headers = createMockHeaders();

      const result = await service.get('/test-url', headers);

      expect(mockFetch).toHaveBeenCalledWith('/test-url', {
        method: 'GET',
        headers,
      });
      expect(result).toEqual(mockResponse);
    });

    it('should throw error when response is not ok', async () => {
      const errorResponse = { message: 'Error occurred' };
      mockFetch.mockResolvedValue(createMockErrorResponse(errorResponse, 500));

      const headers = createMockHeaders();

      await expect(service.get('/test-url', headers)).rejects.toThrow('Network response was not ok');
    });
  });

  describe('post', () => {
    it('should make a POST request with provided headers', async () => {
      const mockResponse = { success: true };
      mockFetch.mockResolvedValue(createMockSuccessResponse(mockResponse));

      const headers = createMockHeaders();

      const result = await service.post('/test-url', headers);

      expect(mockFetch).toHaveBeenCalledWith('/test-url', {
        method: 'POST',
        headers,
      });
      expect(result).toEqual(mockResponse);
    });

    it('should include error details when request fails', async () => {
      const errorResponse = { message: 'Validation error', code: 400 };
      mockFetch.mockResolvedValue(createMockErrorResponse(errorResponse, 400));

      const headers = createMockHeaders();

      await expectApiError(() => service.post('/test-url', headers), 'Network response was not ok', 400, errorResponse);
    });
  });

  describe('postEntity', () => {
    it('should make a POST request with JSON body and Content-Type header', async () => {
      const mockResponse = { id: 1 };
      mockFetch.mockResolvedValue(createMockSuccessResponse(mockResponse));

      const headers = createMockHeaders();

      const entity = JSON.stringify({ name: 'test' });

      const result = await service.postEntity('/test-url', headers, entity);

      expect(mockFetch).toHaveBeenCalledWith(
        '/test-url',
        expect.objectContaining({
          method: 'POST',
          body: entity,
        })
      );

      const callArgs = mockFetch.mock.calls[0][1];
      expect(callArgs.headers.get('Content-Type')).toBe('application/json');
      expect(result).toEqual(mockResponse);
    });

    it('should add Content-Type header without overwriting existing headers', async () => {
      const mockResponse = { success: true };
      mockFetch.mockResolvedValue(createMockSuccessResponse(mockResponse));

      const headers = createMockHeaders('test-token', { 'X-Custom-Header': 'custom-value' });

      const entity = JSON.stringify({ data: 'test' });

      await service.postEntity('/test-url', headers, entity);

      const callArgs = mockFetch.mock.calls[0][1];
      expect(callArgs.headers.get('X-CSRF-TOKEN')).toBe('test-token');
      expect(callArgs.headers.get('X-Custom-Header')).toBe('custom-value');
      expect(callArgs.headers.get('Content-Type')).toBe('application/json');
    });
  });

  describe('error handling', () => {
    it('should attach response body and status to error object', async () => {
      const errorBody = {
        message: 'Resource not found',
        code: 'NOT_FOUND',
        details: 'Extension with id 123 does not exist',
      };

      mockFetch.mockResolvedValue(createMockErrorResponse(errorBody, 404));

      const headers = createMockHeaders();

      await expectApiError(() => service.get('/test-url', headers), 'Network response was not ok', 404, errorBody);
    });
  });
});
