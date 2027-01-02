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

import { clearMessages, closeExpired, closeMessage, Message, messages$, notifyConnectionLost, notifyError, notifyResponse, notifySuccess, SUCCESS_DURATION_MS } from './notification.util';

describe('notification.util', () => {
  let shown: Message[] = [];
  const subscription = messages$.subscribe((messages) => (shown = messages));

  beforeEach(() => {
    vi.useFakeTimers();
    vi.spyOn(console, 'error').mockImplementation(() => {});
    clearMessages();
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  afterAll(() => subscription.unsubscribe());

  const lines = () => shown.map((message) => message.lines);

  it('shows a success for ten seconds', () => {
    notifySuccess('hello');
    vi.advanceTimersByTime(SUCCESS_DURATION_MS - 1);
    closeExpired();
    expect(lines()).toEqual([['hello']]);
    vi.advanceTimersByTime(1);
    closeExpired();
    expect(lines()).toEqual([]);
  });

  it('shows an error until the user closes it', () => {
    notifyError(['first reason', 'second reason']);
    vi.advanceTimersByTime(60 * 60 * 1000);
    closeExpired();
    expect(lines()).toEqual([['first reason', 'second reason']]);
    closeMessage(shown[0].id);
    expect(lines()).toEqual([]);
  });

  it('takes an error away when the same action works', () => {
    notifyError('failed', 'repo:ext');
    notifyError('other', 'repo:other');
    notifyResponse({ message: 'Started.', eventId: 'evt-1' }, 'repo:ext');
    expect(lines()).toEqual([['other'], ['Started. EventId: evt-1']]);
  });

  it('takes an error away when the action works without a message', () => {
    notifyError('failed', 'repo:ext');
    notifyResponse({ success: true }, 'repo:ext');
    expect(lines()).toEqual([]);
  });

  it('shows the message without an event', () => {
    notifyResponse({ message: 'Done' });
    expect(lines()).toEqual([['Done']]);
  });

  it('does not throw when the answer is empty', () => {
    expect(() => notifyResponse(null)).not.toThrow();
  });

  it('says once that the connection is lost', () => {
    notifyConnectionLost();
    notifyConnectionLost();
    expect(lines()).toEqual([['The connection was lost. The work goes on in the shop.']]);
  });
});
