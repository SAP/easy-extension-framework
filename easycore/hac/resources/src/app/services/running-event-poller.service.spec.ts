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
import { RunningEventPollerService } from './running-event-poller.service';
import { EasyExtensionService } from './extension';
import { ExtensionStoreService } from '../stores';
import { createMockExtension } from '../../test-utils';

describe('RunningEventPollerService', () => {
  let service: RunningEventPollerService;
  let mockExtService: { getExtensionsForRepository: jest.Mock };
  let mockStore: { updateExtension: jest.Mock };

  beforeEach(() => {
    jest.useFakeTimers();
    mockExtService = { getExtensionsForRepository: jest.fn().mockResolvedValue([]) };
    mockStore = { updateExtension: jest.fn() };

    TestBed.configureTestingModule({
      providers: [
        RunningEventPollerService,
        { provide: EasyExtensionService, useValue: mockExtService },
        { provide: ExtensionStoreService, useValue: mockStore },
      ],
    });
    service = TestBed.inject(RunningEventPollerService);
  });

  afterEach(() => {
    service.stopPolling();
    jest.clearAllTimers();
    jest.useRealTimers();
    jest.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it('should create', () => {
    expect(service).toBeTruthy();
  });

  it('isPolling returns false initially', () => {
    expect(service.isPolling).toBe(false);
  });

  it('startPolling sets isPolling to true', () => {
    service.startPolling('ext-1', 'repo-1');
    expect(service.isPolling).toBe(true);
    expect(service.pollingForId).toBe('ext-1');
  });

  it('stopPolling clears the interval', () => {
    service.startPolling('ext-1', 'repo-1');
    service.stopPolling();
    expect(service.isPolling).toBe(false);
    expect(service.pollingForId).toBeUndefined();
  });

  it('does not start a second interval for the same extension', () => {
    const setIntervalSpy = jest.spyOn(globalThis, 'setInterval');
    service.startPolling('ext-1', 'repo-1');
    service.startPolling('ext-1', 'repo-1');
    expect(setIntervalSpy).toHaveBeenCalledTimes(1);
  });

  it('stops old interval and starts new one when different extension is polled', () => {
    service.startPolling('ext-1', 'repo-1');
    const clearSpy = jest.spyOn(globalThis, 'clearInterval');
    service.startPolling('ext-2', 'repo-1');
    expect(clearSpy).toHaveBeenCalled();
    expect(service.pollingForId).toBe('ext-2');
  });

  it('emits on extension$ and calls updateExtension on tick', async () => {
    const running = createMockExtension({ id: 'ext-1', code: 'ext-1', lastEventStatus: 'RUNNING' });
    mockExtService.getExtensionsForRepository.mockResolvedValue([running]);

    const emitted: any[] = [];
    service.extension$.subscribe(e => emitted.push(e));

    service.startPolling('ext-1', 'repo-1');
    jest.advanceTimersByTime(3001);
    await Promise.resolve();

    expect(mockStore.updateExtension).toHaveBeenCalled();
    expect(emitted).toHaveLength(1);
    expect(emitted[0].id).toBe('ext-1');
  });

  it('stops polling automatically when status is no longer RUNNING', async () => {
    const done = createMockExtension({ id: 'ext-1', code: 'ext-1', lastEventStatus: 'SUCCESS' });
    mockExtService.getExtensionsForRepository.mockResolvedValue([done]);

    service.startPolling('ext-1', 'repo-1');
    jest.advanceTimersByTime(3001);
    await Promise.resolve();

    expect(service.isPolling).toBe(false);
  });
});
