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

import { TestBed } from '@angular/core/testing';
import { EasyHacApiService } from './easy-hac-api.service';
import { createMockHeaders, createMockSuccessResponse, createMockErrorResponse } from '../../../test-utils';

describe('EasyHacApiService', () => {
  let service: EasyHacApiService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [EasyHacApiService] });
    service = TestBed.inject(EasyHacApiService);
    globalThis.fetch = jest.fn();
  });

  afterEach(() => {
    jest.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('get', () => {
    it('should make a GET request with provided headers', async () => {
      const mockData = { data: 'test' };
      (fetch as jest.Mock).mockResolvedValue(createMockSuccessResponse(mockData));

      const result = await service.get('/test-url', createMockHeaders());

      expect(fetch).toHaveBeenCalledWith('/test-url', { method: 'GET', headers: expect.any(Headers) });
      expect(result).toEqual(mockData);
    });

    it('should throw when response is not ok', async () => {
      (fetch as jest.Mock).mockResolvedValue(createMockErrorResponse({ message: 'Error' }, 500));

      await expect(service.get('/test-url', createMockHeaders())).rejects.toThrow('Network response was not ok');
    });

    it('should attach status and response body to the thrown error', async () => {
      const errorBody = { message: 'Server Error' };
      (fetch as jest.Mock).mockResolvedValue(createMockErrorResponse(errorBody, 500));

      try {
        await service.get('/test-url', createMockHeaders());
        fail('Expected an error to be thrown');
      } catch (error: any) {
        expect(error.status).toBe(500);
        expect(error.response).toEqual(errorBody);
      }
    });
  });

  describe('post', () => {
    it('should make a POST request with provided headers', async () => {
      const mockData = { success: true };
      (fetch as jest.Mock).mockResolvedValue(createMockSuccessResponse(mockData));

      const result = await service.post('/test-url', createMockHeaders());

      expect(fetch).toHaveBeenCalledWith('/test-url', { method: 'POST', headers: expect.any(Headers) });
      expect(result).toEqual(mockData);
    });

    it('should throw when response is not ok', async () => {
      (fetch as jest.Mock).mockResolvedValue(createMockErrorResponse({ message: 'Bad Request' }, 400));

      await expect(service.post('/test-url', createMockHeaders())).rejects.toThrow('Network response was not ok');
    });
  });

  describe('postEntity', () => {
    it('should POST with a JSON body and add Content-Type header', async () => {
      const mockData = { id: 1 };
      (fetch as jest.Mock).mockResolvedValue(createMockSuccessResponse(mockData));
      const body = JSON.stringify({ name: 'test' });

      const result = await service.postEntity('/test-url', createMockHeaders(), body);

      const callArgs = (fetch as jest.Mock).mock.calls[0][1];
      expect(callArgs.method).toBe('POST');
      expect(callArgs.body).toBe(body);
      expect(callArgs.headers.get('Content-Type')).toBe('application/json');
      expect(result).toEqual(mockData);
    });

    it('should preserve existing headers when adding Content-Type', async () => {
      (fetch as jest.Mock).mockResolvedValue(createMockSuccessResponse({}));
      const headers = createMockHeaders('my-token', { 'X-Custom': 'custom-value' });

      await service.postEntity('/test-url', headers, '{}');

      const callArgs = (fetch as jest.Mock).mock.calls[0][1];
      expect(callArgs.headers.get('X-CSRF-TOKEN')).toBe('my-token');
      expect(callArgs.headers.get('X-Custom')).toBe('custom-value');
      expect(callArgs.headers.get('Content-Type')).toBe('application/json');
    });

    it('should throw when postEntity response is not ok', async () => {
      (fetch as jest.Mock).mockResolvedValue(createMockErrorResponse({ error: 'fail' }, 422));

      await expect(service.postEntity('/test-url', createMockHeaders(), '{}')).rejects.toThrow('Network response was not ok');
    });
  });
});
