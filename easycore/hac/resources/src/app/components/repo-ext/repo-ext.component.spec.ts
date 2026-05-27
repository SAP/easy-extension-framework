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

import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RepoExtComponent } from './repo-ext.component';
import { EasyExtensionService, EasyInstallerService, InstallerEventType } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { createMockExtensions } from '../../../test-utils';

describe('RepoExtComponent', () => {
  let component: RepoExtComponent;
  let fixture: ComponentFixture<RepoExtComponent>;
  let mockExtService: { getExtensionsForRepository: jest.Mock };
  let mockInstallerService: {
    installExtension: jest.Mock;
    reinstallExtension: jest.Mock;
    uninstallExtension: jest.Mock;
  };
  let store: ExtensionStoreService;

  beforeEach(async () => {
    mockExtService = { getExtensionsForRepository: jest.fn().mockResolvedValue([]) };
    mockInstallerService = {
      installExtension: jest.fn().mockResolvedValue({ eventId: 'evt-1' }),
      reinstallExtension: jest.fn().mockResolvedValue({ eventId: 'evt-2' }),
      uninstallExtension: jest.fn().mockResolvedValue({}),
    };

    await TestBed.configureTestingModule({
      imports: [RepoExtComponent],
      providers: [
        { provide: EasyExtensionService, useValue: mockExtService },
        { provide: EasyInstallerService, useValue: mockInstallerService },
        ExtensionStoreService,
      ],
    }).compileComponents();

    store = TestBed.inject(ExtensionStoreService);
    fixture = TestBed.createComponent(RepoExtComponent);
    component = fixture.componentInstance;
    component.repoCode = 'test-repo';
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should call getExtensionsForRepository on init', async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    expect(mockExtService.getExtensionsForRepository).toHaveBeenCalledWith(
      'test-repo',
      expect.any(String),
      expect.any(Headers)
    );
  });

  it('should store loaded extensions in ExtensionStoreService', async () => {
    const exts = createMockExtensions(2, { repoCode: 'test-repo' });
    mockExtService.getExtensionsForRepository.mockResolvedValue(exts);
    fixture.detectChanges();
    await fixture.whenStable();

    expect(store.extensions).toHaveLength(2);
  });

  it('filterValueChanged should update the filter without errors', () => {
    fixture.detectChanges();
    const input = { value: 'search-term' } as HTMLInputElement;
    const event = { target: input } as unknown as Event;
    expect(() => component.filterValueChanged(event)).not.toThrow();
  });

  describe('performAction', () => {
    beforeEach(() => {
      fixture.detectChanges();
    });

    it('should call installExtension for INSTALL_EXTENSION event type', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.INSTALL_EXTENSION },
      });
      await component.performAction(event);
      expect(mockInstallerService.installExtension).toHaveBeenCalledWith(
        'test-repo', 'ext-1', undefined, expect.any(String), expect.any(Headers)
      );
    });

    it('should call reinstallExtension for RELOAD_EXTENSION event type', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.RELOAD_EXTENSION },
      });
      await component.performAction(event);
      expect(mockInstallerService.reinstallExtension).toHaveBeenCalledWith(
        'test-repo', 'ext-1', expect.any(String), expect.any(Headers)
      );
    });

    it('should call uninstallExtension for UNINSTALL_EXTENSION event type', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.UNINSTALL_EXTENSION },
      });
      await component.performAction(event);
      expect(mockInstallerService.uninstallExtension).toHaveBeenCalledWith(
        'test-repo', 'ext-1', expect.any(String), expect.any(Headers)
      );
    });

    it('should set busy=false after action completes', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.UNINSTALL_EXTENSION },
      });
      await component.performAction(event);
      expect(component.busy).toBe(false);
    });
  });
});
