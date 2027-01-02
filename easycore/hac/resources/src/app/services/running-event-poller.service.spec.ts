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
import { messages$ } from '../utils/notification.util';
import { createMockExtension } from '../../test-utils';

describe('RunningEventPollerService', () => {
  let service: RunningEventPollerService;
  let mockExtService: { getExtensionsForRepository: vi.Mock };
  let mockStore: { updateExtension: vi.Mock };

  beforeEach(() => {
    vi.useFakeTimers();
    mockExtService = { getExtensionsForRepository: vi.fn().mockResolvedValue([]) };
    mockStore = { updateExtension: vi.fn() };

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
    vi.clearAllTimers();
    vi.useRealTimers();
    vi.restoreAllMocks();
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
    const setTimeoutSpy = vi.spyOn(globalThis, 'setTimeout');
    service.startPolling('ext-1', 'repo-1');
    service.startPolling('ext-1', 'repo-1');
    expect(setTimeoutSpy).toHaveBeenCalledTimes(1);
  });

  it('stops old interval and starts new one when different extension is polled', () => {
    service.startPolling('ext-1', 'repo-1');
    const clearSpy = vi.spyOn(globalThis, 'clearTimeout');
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
    vi.advanceTimersByTime(3001);
    await Promise.resolve();

    expect(mockStore.updateExtension).toHaveBeenCalled();
    expect(emitted).toHaveLength(1);
    expect(emitted[0].id).toBe('ext-1');
  });

  it('stops polling automatically when status is no longer RUNNING', async () => {
    const done = createMockExtension({ id: 'ext-1', code: 'ext-1', lastEventStatus: 'SUCCESS' });
    mockExtService.getExtensionsForRepository.mockResolvedValue([done]);

    service.startPolling('ext-1', 'repo-1');
    vi.advanceTimersByTime(3001);
    await Promise.resolve();

    expect(service.isPolling).toBe(false);
  });

  it('waits longer after each error, and asks often again when the server answers', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {});
    const calls = () => mockExtService.getExtensionsForRepository.mock.calls.length;
    const running = createMockExtension({ id: 'ext-1', code: 'ext-1', lastEventStatus: 'RUNNING' });
    mockExtService.getExtensionsForRepository.mockRejectedValue(new TypeError('Failed to fetch'));
    let shown: string[] = [];
    const subscription = messages$.subscribe(messages => (shown = messages.flatMap(({ lines }) => lines)));

    service.startPolling('ext-1', 'repo-1');
    await vi.advanceTimersByTimeAsync(3_000);
    expect(calls()).toBe(1);
    expect(shown).toEqual(['The connection was lost. The work goes on in the shop.']);
    await vi.advanceTimersByTimeAsync(5_999);
    expect(calls()).toBe(1);
    await vi.advanceTimersByTimeAsync(1);
    expect(calls()).toBe(2);
    await vi.advanceTimersByTimeAsync(12_000 + 24_000 + 30_000);
    expect(calls()).toBe(5);

    mockExtService.getExtensionsForRepository.mockResolvedValue([running]);
    await vi.advanceTimersByTimeAsync(30_000);
    expect(shown).toEqual([]);
    await vi.advanceTimersByTimeAsync(3_000);
    expect(calls()).toBe(7);
    subscription.unsubscribe();
  });
});
