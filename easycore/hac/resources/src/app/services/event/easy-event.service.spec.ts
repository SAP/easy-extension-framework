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
import { EasyEventService } from './easy-event.service';
import { EasyHacApiService } from '../common';
import { createMockHeaders } from '../../../test-utils';

describe('EasyEventService', () => {
  let service: EasyEventService;
  let mockApi: { get: jest.Mock };

  beforeEach(() => {
    mockApi = { get: jest.fn() };
    TestBed.configureTestingModule({
      providers: [
        EasyEventService,
        { provide: EasyHacApiService, useValue: mockApi },
      ],
    });
    service = TestBed.inject(EasyEventService);
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('getEventDetails', () => {
    it('should call GET on the event details endpoint', async () => {
      const eventData = { eventId: 'evt-1', status: 'SUCCESS' };
      mockApi.get.mockResolvedValue(eventData);

      const result = await service.getEventDetails('repo-1', 'ext-1', '/ctx', createMockHeaders());

      expect(mockApi.get).toHaveBeenCalledWith(
        '/ctx/easyhac/event/latest/extension/ext-1/repository/repo-1',
        expect.any(Headers)
      );
      expect(result).toEqual(eventData);
    });

    it('should encode both repository and extension in the URL', async () => {
      mockApi.get.mockResolvedValue({});

      await service.getEventDetails('my-repo', 'my-ext', '/app', createMockHeaders());

      const url = mockApi.get.mock.calls[0][0];
      expect(url).toContain('my-ext');
      expect(url).toContain('my-repo');
    });

    it('should propagate errors from the API', async () => {
      mockApi.get.mockRejectedValue(new Error('Unauthorized'));

      await expect(
        service.getEventDetails('repo-1', 'ext-1', '/ctx', createMockHeaders())
      ).rejects.toThrow('Unauthorized');
    });
  });
});
