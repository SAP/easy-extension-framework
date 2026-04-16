import { describe, it, expect, beforeEach } from 'vitest';
import { extensionStore } from './extension-store';
import { get } from 'svelte/store';
import type { Extension } from './extension-store';
import { createMockExtension } from '../test-utils';

describe('extension-store', () => {
  let mockExtension: Extension;

  beforeEach(() => {
    mockExtension = createMockExtension();
    extensionStore.reset();
  });

  describe('setExtensions', () => {
    it('should set extensions array', () => {
      const extensions = [mockExtension];
      extensionStore.setExtensions(extensions);

      const storeValue = get(extensionStore);
      expect(storeValue).toEqual(extensions);
    });

    it('should replace existing extensions', () => {
      extensionStore.setExtensions([mockExtension]);

      const newExtension = createMockExtension({ code: 'new-extension', id: 'new-extension' });
      extensionStore.setExtensions([newExtension]);

      const storeValue = get(extensionStore);
      expect(storeValue).toHaveLength(1);
      expect(storeValue[0].code).toBe('new-extension');
    });
  });

  describe('updateExtension', () => {
    beforeEach(() => {
      extensionStore.setExtensions([mockExtension]);
    });

    it('should update specific extension by code', () => {
      extensionStore.updateExtension('test-extension', {
        progressPercentage: '50',
        lastEventStatus: 'RUNNING',
      });

      const storeValue = get(extensionStore);
      expect(storeValue[0].progressPercentage).toBe('50');
      expect(storeValue[0].lastEventStatus).toBe('RUNNING');
    });

    it('should not modify other extensions', () => {
      const extension2 = createMockExtension({ code: 'extension-2', id: 'extension-2' });
      extensionStore.setExtensions([mockExtension, extension2]);

      extensionStore.updateExtension('test-extension', {
        progressPercentage: '75',
      });

      const storeValue = get(extensionStore);
      expect(storeValue[0].progressPercentage).toBe('75');
      expect(storeValue[1].progressPercentage).toBe('0');
    });

    it('should handle updating non-existent extension gracefully', () => {
      extensionStore.updateExtension('non-existent', {
        progressPercentage: '100',
      });

      const storeValue = get(extensionStore);
      expect(storeValue).toHaveLength(1);
      expect(storeValue[0].code).toBe('test-extension');
    });

    it('should allow partial updates', () => {
      const originalInstalled = mockExtension.installed;

      extensionStore.updateExtension('test-extension', {
        lastEventStatus: 'SUCCESS',
      });

      const storeValue = get(extensionStore);
      expect(storeValue[0].lastEventStatus).toBe('SUCCESS');
      expect(storeValue[0].installed).toBe(originalInstalled);
    });
  });

  describe('reset', () => {
    it('should clear all extensions', () => {
      extensionStore.setExtensions([mockExtension]);
      extensionStore.reset();

      const storeValue = get(extensionStore);
      expect(storeValue).toEqual([]);
    });

    it('should return empty array after reset', () => {
      const extensions = [mockExtension, createMockExtension({ code: 'ext-2', id: 'ext-2' })];
      extensionStore.setExtensions(extensions);
      extensionStore.reset();

      const storeValue = get(extensionStore);
      expect(storeValue).toHaveLength(0);
    });
  });

  describe('subscribe', () => {
    it('should notify subscribers on changes', () => {
      let notificationCount = 0;
      let latestValue: Extension[] = [];

      const unsubscribe = extensionStore.subscribe((value) => {
        notificationCount++;
        latestValue = value;
      });

      expect(notificationCount).toBe(1); // Initial subscription

      extensionStore.setExtensions([mockExtension]);
      expect(notificationCount).toBe(2);
      expect(latestValue).toHaveLength(1);

      extensionStore.updateExtension('test-extension', { progressPercentage: '50' });
      expect(notificationCount).toBe(3);
      expect(latestValue[0].progressPercentage).toBe('50');

      unsubscribe();
    });
  });
});
