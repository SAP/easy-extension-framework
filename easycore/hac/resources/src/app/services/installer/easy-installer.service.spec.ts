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
import { EasyInstallerService } from './easy-installer.service';
import { EasyHacApiService } from '../common';
import { InstallerEventType } from './installer-event.type';
import { createMockHeaders } from '../../../test-utils';

describe('EasyInstallerService', () => {
  let service: EasyInstallerService;
  let mockApi: { postEntity: jest.Mock };

  const ctx = '/ctx';
  const headers = createMockHeaders();
  const installerUrl = `${ctx}/easyhac/installer/process`;

  beforeEach(() => {
    mockApi = { postEntity: jest.fn().mockResolvedValue({ success: true }) };
    TestBed.configureTestingModule({
      providers: [
        EasyInstallerService,
        { provide: EasyHacApiService, useValue: mockApi },
      ],
    });
    service = TestBed.inject(EasyInstallerService);
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('updateRepository', () => {
    it('should post to the installer URL with UPDATE_REPOSITORY event type', async () => {
      await service.updateRepository('repo-1', ctx, headers);

      expect(mockApi.postEntity).toHaveBeenCalledWith(
        installerUrl,
        headers,
        expect.stringContaining(InstallerEventType.UPDATE_REPOSITORY)
      );
    });

    it('should include repository in the payload', async () => {
      await service.updateRepository('repo-1', ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.repository).toBe('repo-1');
    });

    it('should set async:false for UPDATE_REPOSITORY', async () => {
      await service.updateRepository('repo-1', ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.async).toBe(false);
    });
  });

  describe('installExtension', () => {
    it('should post with INSTALL_EXTENSION event type', async () => {
      await service.installExtension('repo-1', 'ext-1', null, ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.eventType).toBe(InstallerEventType.INSTALL_EXTENSION);
    });

    it('should include extension in the payload', async () => {
      await service.installExtension('repo-1', 'ext-1', null, ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.extension).toBe('ext-1');
    });

    it('should include configuration when provided', async () => {
      const config = JSON.stringify({ key: 'value' });
      await service.installExtension('repo-1', 'ext-1', config, ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.configuration).toBe(config);
    });

    it('should omit configuration when not provided', async () => {
      await service.installExtension('repo-1', 'ext-1', null, ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.configuration).toBeUndefined();
    });
  });

  describe('reinstallExtension', () => {
    it('should post with RELOAD_EXTENSION event type', async () => {
      await service.reinstallExtension('repo-1', 'ext-1', ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.eventType).toBe(InstallerEventType.RELOAD_EXTENSION);
      expect(payload.extension).toBe('ext-1');
    });
  });

  describe('uninstallExtension', () => {
    it('should post with UNINSTALL_EXTENSION event type', async () => {
      await service.uninstallExtension('repo-1', 'ext-1', ctx, headers);
      const payload = JSON.parse(mockApi.postEntity.mock.calls[0][2]);
      expect(payload.eventType).toBe(InstallerEventType.UNINSTALL_EXTENSION);
      expect(payload.extension).toBe('ext-1');
    });
  });
});
