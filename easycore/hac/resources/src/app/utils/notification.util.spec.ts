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

import { notifySuccess, notifyResponse, notifyError } from './notification.util';

function defineHac(impl: () => unknown) {
  Object.defineProperty(globalThis, 'hac', { get: impl, configurable: true });
}

function removeHac() {
  try { Object.defineProperty(globalThis, 'hac', { value: undefined, configurable: true }); } catch { /* ignore */ }
}

describe('notification.util', () => {
  afterEach(() => {
    jest.restoreAllMocks();
    removeHac();
  });

  describe('notifySuccess', () => {
    it('logs the message via console.debug', () => {
      const spy = jest.spyOn(console, 'debug');
      notifySuccess('test message');
      expect(spy).toHaveBeenCalledWith('[Notification]', 'test message');
    });

    it('calls hac.global.notify when available', () => {
      const notify = jest.fn();
      defineHac(() => ({ global: { notify } }));
      notifySuccess('hello');
      expect(notify).toHaveBeenCalledWith('hello');
    });

    it('does not throw when hac is not defined', () => {
      expect(() => notifySuccess('safe')).not.toThrow();
    });

    it('does not throw when hac.global.notify throws', () => {
      defineHac(() => ({ global: { notify: () => { throw new Error('hac error'); } } }));
      expect(() => notifySuccess('safe')).not.toThrow();
    });

    it('catches TypeError when accessing hac throws', () => {
      defineHac(() => { throw new TypeError('hac not accessible'); });
      expect(() => notifySuccess('safe')).not.toThrow();
    });
  });

  describe('notifyResponse', () => {
    it('includes eventId in the message when present', () => {
      const spy = jest.spyOn(console, 'debug');
      notifyResponse({ message: 'Started', eventId: 'evt-1' });
      expect(spy).toHaveBeenCalledWith('[Notification]', 'Started. EventId: evt-1');
    });

    it('uses only message when eventId is absent', () => {
      const spy = jest.spyOn(console, 'debug');
      notifyResponse({ message: 'Done' });
      expect(spy).toHaveBeenCalledWith('[Notification]', 'Done');
    });

    it('does not throw when response is malformed', () => {
      expect(() => notifyResponse(null)).not.toThrow();
    });
  });

  describe('notifyError', () => {
    it('logs via console.error', () => {
      const spy = jest.spyOn(console, 'error');
      notifyError('something failed');
      expect(spy).toHaveBeenCalledWith('[Notification Error]', 'something failed');
    });

    it('calls hac.global.error when available', () => {
      const error = jest.fn();
      defineHac(() => ({ global: { error } }));
      notifyError('bad thing');
      expect(error).toHaveBeenCalledWith('bad thing');
    });

    it('does not throw when hac is not defined', () => {
      expect(() => notifyError('safe')).not.toThrow();
    });

    it('does not throw when hac.global.error throws', () => {
      defineHac(() => ({ global: { error: () => { throw new Error('hac error'); } } }));
      expect(() => notifyError('safe')).not.toThrow();
    });
  });
});
