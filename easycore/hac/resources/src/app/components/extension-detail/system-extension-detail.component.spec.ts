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
import { SystemExtensionDetailComponent } from './system-extension-detail.component';
import { createMockExtension } from '../../../test-utils';
import { EasyExtensionService, InstallerEventType, RunningEventPollerService } from '../../services';
import { RepositoryService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { BehaviorSubject, Subject } from 'rxjs';

describe('SystemExtensionDetailComponent', () => {
  let component: SystemExtensionDetailComponent;
  let fixture: ComponentFixture<SystemExtensionDetailComponent>;
  let repositoryServiceMock: { getReleases: ReturnType<typeof vi.fn>; getRepositories: ReturnType<typeof vi.fn> };

  function triggerChanges() {
    component.ngOnChanges({
      extension: { currentValue: component.extension, previousValue: undefined, firstChange: true, isFirstChange: () => true },
      open: { currentValue: component.open, previousValue: undefined, firstChange: true, isFirstChange: () => true },
    });
    fixture.detectChanges();
  }

  beforeEach(async () => {
    repositoryServiceMock = {
      getReleases: vi.fn().mockResolvedValue(['v3.0.0', 'v2.0.0', 'v1.0.0']),
      getRepositories: vi.fn().mockResolvedValue([{ code: 'sys-repo', release: 'v2.0.0' }]),
    };

    await TestBed.configureTestingModule({
      imports: [SystemExtensionDetailComponent],
      providers: [
        { provide: EasyExtensionService, useValue: { getExtensionsForRepository: vi.fn().mockResolvedValue([]) } },
        { provide: RepositoryService, useValue: repositoryServiceMock },
        { provide: ExtensionStoreService, useValue: {
          extensions$: new BehaviorSubject([]),
          setExtensions: vi.fn(),
          get extensions() { return []; },
        }},
        { provide: RunningEventPollerService, useValue: {
          extension$: new Subject(),
          startPolling: vi.fn(),
          stopPolling: vi.fn(),
          get isPolling() { return false; },
          get pollingForId() { return undefined; },
        }},
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SystemExtensionDetailComponent);
    component = fixture.componentInstance;
    component.extension = createMockExtension({ system: true, installed: true });
    component.repoCode = 'sys-repo';
    component.open = true;
    triggerChanges();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  function setExt(overrides = {}) {
    const ext = createMockExtension({ system: true, ...overrides });
    component.extension = ext;
    component.liveExtension = { ...ext };
  }

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('loadReleases', () => {
    it('populates releases and sets selectedRelease to releases[0] (newest)', async () => {
      await component.loadReleases();
      expect(component.releases).toEqual(['v3.0.0', 'v2.0.0', 'v1.0.0']);
      expect(component.selectedRelease).toBe('v3.0.0');
    });

    it('sets selectedRelease to releases[0] regardless of currentRepoRelease', async () => {
      repositoryServiceMock.getRepositories.mockResolvedValue([{ code: 'sys-repo', release: 'v2.0.0' }]);
      await component.loadReleases();
      expect(component.selectedRelease).toBe('v3.0.0');
    });

    it('sets currentRepoRelease from getRepositories response', async () => {
      await component.loadReleases();
      expect(component.installedVersion).toBe('v2.0.0');
    });

    it('falls back to the release of the extension when no matching repo in getRepositories', async () => {
      repositoryServiceMock.getRepositories.mockResolvedValue([{ code: 'other-repo', release: 'v1.0.0' }]);
      setExt({ installed: true, version: { installed: '1.0.0' }, revision: { installed: 'v5.0.0' } });
      await component.loadReleases();
      expect(component.installedVersion).toBe('v5.0.0');
    });

    it('handles empty releases array gracefully', async () => {
      repositoryServiceMock.getReleases.mockResolvedValue([]);
      await component.loadReleases();
      expect(component.releases).toEqual([]);
      expect(component.selectedRelease).toBe('');
    });
  });

  describe('installedVersion', () => {
    it('falls back to the release of the extension when currentRepoRelease is empty', () => {
      setExt({ installed: true, version: { installed: '1.0.0' }, revision: { installed: 'v3.0.0' } });
      component.currentRepoRelease = '';
      expect(component.installedVersion).toBe('v3.0.0');
    });

    it('returns "-" when not installed and no repoRelease', () => {
      setExt({ installed: false });
      component.currentRepoRelease = '';
      expect(component.installedVersion).toBe('-');
    });
  });

  describe('releaseAction', () => {
    beforeEach(() => {
      component.releases = ['v3.0.0', 'v2.0.0', 'v1.0.0'];
      component.currentRepoRelease = 'v2.0.0';
    });

    it('returns null when selectedRelease equals currentRepoRelease', () => {
      component.selectedRelease = 'v2.0.0';
      expect(component.releaseAction).toBeNull();
    });

    it('returns null when currentRepoRelease is empty', () => {
      component.currentRepoRelease = '';
      component.selectedRelease = 'v3.0.0';
      expect(component.releaseAction).toBeNull();
    });

    it('returns null when selectedRelease is empty', () => {
      component.selectedRelease = '';
      expect(component.releaseAction).toBeNull();
    });

    it('returns "upgrade" when selectedRelease is newer (lower index)', () => {
      component.selectedRelease = 'v3.0.0'; // index 0, current is index 1
      expect(component.releaseAction).toBe('upgrade');
    });

    it('returns "downgrade" when selectedRelease is older (higher index)', () => {
      component.selectedRelease = 'v1.0.0'; // index 2, current is index 1
      expect(component.releaseAction).toBe('downgrade');
    });

    it('returns null when selectedRelease is not in releases list', () => {
      component.selectedRelease = 'v4.0.0';
      expect(component.releaseAction).toBeNull();
    });

    it('returns null when currentRepoRelease is not in releases list', () => {
      component.currentRepoRelease = 'v0.9.0';
      component.selectedRelease = 'v3.0.0';
      expect(component.releaseAction).toBeNull();
    });
  });

  describe('handleUpdateToReleaseClick', () => {
    it('emits UPDATE_REPOSITORY action with the selected release', () => {
      const emitted: CustomEvent[] = [];
      component.action.subscribe(e => emitted.push(e));
      component.selectedRelease = 'v2.0.0';
      component.handleUpdateToReleaseClick();
      expect(emitted[0].detail.eventType).toBe(InstallerEventType.UPDATE_REPOSITORY);
      expect(emitted[0].detail.release).toBe('v2.0.0');
    });

    it('does not emit when no release is selected', () => {
      const emitted: CustomEvent[] = [];
      component.action.subscribe(e => emitted.push(e));
      component.selectedRelease = '';
      component.handleUpdateToReleaseClick();
      expect(emitted).toHaveLength(0);
    });
  });

  it('emits close event on handleClose', () => {
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleClose();
    expect(closeSpy).toHaveBeenCalled();
  });

  it('emits RELOAD_EXTENSION (reinstall) and does NOT close', () => {
    const emitted: CustomEvent[] = [];
    component.action.subscribe(e => emitted.push(e));
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleReinstallClick();
    expect(emitted[0].detail.eventType).toBe(InstallerEventType.RELOAD_EXTENSION);
    expect(closeSpy).not.toHaveBeenCalled();
  });

  it('emits UNINSTALL_EXTENSION action and does NOT close', () => {
    const emitted: CustomEvent[] = [];
    component.action.subscribe(e => emitted.push(e));
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleUninstallClick();
    expect(emitted[0].detail.eventType).toBe(InstallerEventType.UNINSTALL_EXTENSION);
    expect(closeSpy).not.toHaveBeenCalled();
  });

  it('handleEventDetailsClick dispatches EVENT_DETAILS_OPEN without closing dialog', () => {
    const dispatchSpy = vi.spyOn(document, 'dispatchEvent');
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    setExt({ id: 'sys-ext' });
    component.repoCode = 'sys-repo';
    component.handleEventDetailsClick();
    expect(dispatchSpy).toHaveBeenCalledWith(expect.objectContaining({ type: 'open-easy-event-details' }));
    expect(closeSpy).not.toHaveBeenCalled();
  });
});
