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
import { firstValueFrom } from 'rxjs';
import { ExtensionStoreService } from './extension-store.service';
import { createMockExtension, createMockExtensions } from '../../test-utils';

describe('ExtensionStoreService', () => {
  let service: ExtensionStoreService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [ExtensionStoreService] });
    service = TestBed.inject(ExtensionStoreService);
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('initial state', () => {
    it('should have an empty extensions list', () => {
      expect(service.extensions).toEqual([]);
    });

    it('extensions$ should emit an empty array', async () => {
      const exts = await firstValueFrom(service.extensions$);
      expect(exts).toEqual([]);
    });
  });

  describe('setExtensions', () => {
    it('should store extensions for a repository', () => {
      const exts = createMockExtensions(2, { repoCode: 'repo-a' });
      service.setExtensions(exts, 'repo-a');
      expect(service.extensions).toHaveLength(2);
    });

    it('should tag all extensions with the provided repoCode', () => {
      const exts = createMockExtensions(2);
      service.setExtensions(exts, 'repo-x');
      expect(service.extensions.every((e) => e.repoCode === 'repo-x')).toBe(true);
    });

    it('should keep extensions from other repositories when adding for a new repo', () => {
      service.setExtensions(createMockExtensions(2, { repoCode: 'repo-a' }), 'repo-a');
      service.setExtensions(createMockExtensions(3, { repoCode: 'repo-b' }), 'repo-b');
      expect(service.extensions).toHaveLength(5);
    });

    it('should replace extensions when called again for the same repo', () => {
      service.setExtensions(createMockExtensions(3, { repoCode: 'repo-a' }), 'repo-a');
      service.setExtensions(createMockExtensions(1, { repoCode: 'repo-a' }), 'repo-a');
      const repoAExts = service.extensions.filter((e) => e.repoCode === 'repo-a');
      expect(repoAExts).toHaveLength(1);
    });

    it('should emit updated list via extensions$', async () => {
      service.setExtensions(createMockExtensions(2, { repoCode: 'repo' }), 'repo');
      const current = await firstValueFrom(service.extensions$);
      expect(current).toHaveLength(2);
    });

    it('should replace entire store when no repoCode is identifiable', () => {
      const exts = [createMockExtension({ code: 'e1', repoCode: undefined })];
      service.setExtensions(exts);
      expect(service.extensions).toHaveLength(1);
    });
  });

  describe('updateExtension', () => {
    it('should update a specific extension by id', () => {
      const ext = createMockExtension({ id: 'ext-1', code: 'ext-1', repoCode: 'repo' });
      service.setExtensions([ext], 'repo');

      service.updateExtension('ext-1', { lastEventStatus: 'SUCCESS' });

      expect(service.extensions[0].lastEventStatus).toBe('SUCCESS');
    });

    it('should not modify other extensions', () => {
      const exts = createMockExtensions(3, { repoCode: 'repo' });
      service.setExtensions(exts, 'repo');

      service.updateExtension('test-extension-1', { lastEventStatus: 'FAILED' });

      expect(service.extensions[1].lastEventStatus).toBeUndefined();
      expect(service.extensions[2].lastEventStatus).toBeUndefined();
    });
  });

  describe('reset', () => {
    it('should clear all extensions', () => {
      service.setExtensions(createMockExtensions(5), 'repo');
      service.reset();
      expect(service.extensions).toEqual([]);
    });

    it('extensions$ should emit empty array after reset', async () => {
      service.setExtensions(createMockExtensions(3), 'repo');
      service.reset();
      const current = await firstValueFrom(service.extensions$);
      expect(current).toEqual([]);
    });
  });
});
