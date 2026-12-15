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
import { EasyExtensionService } from './easy-extension.service';
import { EasyHacApiService } from '../common';
import { createMockHeaders } from '../../../test-utils';

describe('EasyExtensionService', () => {
  let service: EasyExtensionService;
  let mockApi: { get: vi.Mock };

  beforeEach(() => {
    mockApi = { get: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        EasyExtensionService,
        { provide: EasyHacApiService, useValue: mockApi },
      ],
    });
    service = TestBed.inject(EasyExtensionService);
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('getExtensionsForRepository', () => {
    it('should call GET on the extensions endpoint for the given repo', async () => {
      const exts = [{ id: 'ext-1', name: 'Extension 1' }];
      mockApi.get.mockResolvedValue(exts);

      const result = await service.getExtensionsForRepository('repo-1', '/ctx', createMockHeaders());

      expect(mockApi.get).toHaveBeenCalledWith(
        '/ctx/easyhac/repositories/repo-1/extensions',
        expect.any(Headers),
        undefined
      );
      expect(result).toEqual(exts);
    });

    it('should include both repository code and context in the URL', async () => {
      mockApi.get.mockResolvedValue([]);

      await service.getExtensionsForRepository('my-repo', '/my-app', createMockHeaders());

      const url = mockApi.get.mock.calls[0][0];
      expect(url).toContain('my-repo');
      expect(url).toContain('/my-app');
    });

    it('should propagate errors from the API', async () => {
      mockApi.get.mockRejectedValue(new Error('Not found'));

      await expect(
        service.getExtensionsForRepository('repo-1', '/ctx', createMockHeaders())
      ).rejects.toThrow('Not found');
    });
  });
});
