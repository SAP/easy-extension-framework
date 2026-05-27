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
import { RepositoryService } from './repository.service';
import { EasyHacApiService } from '../common';
import { createMockHeaders } from '../../../test-utils';

describe('RepositoryService', () => {
  let service: RepositoryService;
  let mockApi: { get: jest.Mock; post: jest.Mock };

  beforeEach(() => {
    mockApi = { get: jest.fn(), post: jest.fn() };
    TestBed.configureTestingModule({
      providers: [
        RepositoryService,
        { provide: EasyHacApiService, useValue: mockApi },
      ],
    });
    service = TestBed.inject(RepositoryService);
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('getRepositories', () => {
    it('should call GET on the repositories list endpoint', async () => {
      const repos = [{ code: 'repo-1', name: 'Repo 1' }];
      mockApi.get.mockResolvedValue(repos);

      const result = await service.getRepositories('/ctx', createMockHeaders());

      expect(mockApi.get).toHaveBeenCalledWith(
        '/ctx/easyhac/repositories/list',
        expect.any(Headers)
      );
      expect(result).toEqual(repos);
    });

    it('should propagate errors from the API', async () => {
      mockApi.get.mockRejectedValue(new Error('Network error'));

      await expect(service.getRepositories('/ctx', createMockHeaders())).rejects.toThrow('Network error');
    });
  });

  describe('updateRepository', () => {
    it('should call POST on the repository update endpoint', async () => {
      mockApi.post.mockResolvedValue({ success: true });

      await service.updateRepository('my-repo', '/ctx', createMockHeaders());

      expect(mockApi.post).toHaveBeenCalledWith(
        '/ctx/easyhac/repositories/my-repo/update',
        expect.any(Headers)
      );
    });

    it('should include the repository code in the URL', async () => {
      mockApi.post.mockResolvedValue({});

      await service.updateRepository('special-repo', '/app', createMockHeaders());

      const url = mockApi.post.mock.calls[0][0];
      expect(url).toContain('special-repo');
    });
  });
});
