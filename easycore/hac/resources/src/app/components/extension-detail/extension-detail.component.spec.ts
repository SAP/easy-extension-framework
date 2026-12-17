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
import { ExtensionDetailComponent } from './extension-detail.component';
import { createMockExtension } from '../../../test-utils';
import { EasyExtensionService, InstallerEventType, RunningEventPollerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { BehaviorSubject, Subject } from 'rxjs';

describe('ExtensionDetailComponent', () => {
  let component: ExtensionDetailComponent;
  let fixture: ComponentFixture<ExtensionDetailComponent>;

  function triggerChanges() {
    component.ngOnChanges({
      extension: { currentValue: component.extension, previousValue: undefined, firstChange: true, isFirstChange: () => true },
      open: { currentValue: component.open, previousValue: undefined, firstChange: true, isFirstChange: () => true },
    });
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExtensionDetailComponent],
      providers: [
        { provide: EasyExtensionService, useValue: { getExtensionsForRepository: vi.fn().mockResolvedValue([]) } },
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

    fixture = TestBed.createComponent(ExtensionDetailComponent);
    component = fixture.componentInstance;
    component.extension = createMockExtension();
    component.repoCode = 'test-repo';
    component.open = true;
    triggerChanges();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  function setExt(overrides = {}) {
    const ext = createMockExtension(overrides);
    component.extension = ext;
    component.liveExtension = { ...ext };
  }

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('eventButtonDesign', () => {
    it('returns Positive for SUCCESS', () => {
      setExt({ lastEventStatus: 'SUCCESS' });
      expect(component.eventButtonDesign).toBe('Positive');
    });

    it('returns Default for undefined status', () => {
      setExt({ lastEventStatus: undefined });
      expect(component.eventButtonDesign).toBe('Default');
    });
  });

  describe('availableVersion', () => {
    it('should return "Local" for local repo', () => {
      setExt({ localRepo: true });
      expect(component.availableVersion).toBe('Local');
    });

    it('should return version@revision for remote extension', () => {
      setExt({ localRepo: false, version: { available: '2.0.0' }, revision: { available: '5' } });
      expect(component.availableVersion).toBe('2.0.0@5');
    });

    it('should return "-" when no version available', () => {
      setExt({ localRepo: false, version: undefined, revision: undefined });
      expect(component.availableVersion).toBe('-');
    });
  });

  describe('installedVersion', () => {
    it('should return "Local" for local repo', () => {
      setExt({ localRepo: true, installed: true });
      expect(component.installedVersion).toBe('Local');
    });

    it('should return version@revision when installed', () => {
      setExt({ localRepo: false, installed: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(component.installedVersion).toBe('1.0.0@3');
    });

    it('should return "-" when not installed', () => {
      setExt({ localRepo: false, installed: false });
      expect(component.installedVersion).toBe('-');
    });

    it('should return release tag for system repo when repoRelease is set', () => {
      setExt({ localRepo: false, installed: true, system: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      component.repoRelease = 'v2.5.0';
      expect(component.installedVersion).toBe('v2.5.0');
    });

    it('should return version@revision for system repo when repoRelease is empty', () => {
      setExt({ localRepo: false, installed: true, system: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      component.repoRelease = '';
      expect(component.installedVersion).toBe('1.0.0@3');
    });

    it('should return version@revision for non-system repo even when repoRelease is set', () => {
      setExt({ localRepo: false, installed: true, system: false, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      component.repoRelease = 'v2.5.0';
      expect(component.installedVersion).toBe('1.0.0@3');
    });
  });

  it('should emit close event on handleClose', () => {
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleClose();
    expect(closeSpy).toHaveBeenCalled();
  });

  describe('handleInstallClick', () => {
    it('should emit action with INSTALL_EXTENSION when no schema', () => {
      setExt({ configurationSchema: null });
      const emitted: CustomEvent[] = [];
      component.action.subscribe(e => emitted.push(e));
      component.handleInstallClick();
      expect(emitted[0].detail.eventType).toBe(InstallerEventType.INSTALL_EXTENSION);
    });

    it('should dispatch easy-installwizard-open when schema present', () => {
      setExt({ configurationSchema: { type: 'object' } });
      const dispatchSpy = vi.spyOn(document, 'dispatchEvent');
      component.handleInstallClick();
      expect(dispatchSpy).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'easy-installwizard-open' })
      );
    });

    it('should NOT close dialog after install (dialog stays open to show progress)', () => {
      setExt({ configurationSchema: null });
      const closeSpy = vi.fn();
      component.close.subscribe(closeSpy);
      component.handleInstallClick();
      expect(closeSpy).not.toHaveBeenCalled();
    });
  });

  // ---------------------------------------------------------------------------
  // handleReloadClick
  // ---------------------------------------------------------------------------
  it('should emit RELOAD_EXTENSION action and NOT close (dialog stays open)', () => {
    const emitted: CustomEvent[] = [];
    component.action.subscribe(e => emitted.push(e));
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleReloadClick();
    expect(emitted[0].detail.eventType).toBe(InstallerEventType.RELOAD_EXTENSION);
    expect(closeSpy).not.toHaveBeenCalled();
  });

  it('should emit UNINSTALL_EXTENSION action and NOT close (dialog stays open)', () => {
    const emitted: CustomEvent[] = [];
    component.action.subscribe(e => emitted.push(e));
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleUninstallClick();
    expect(emitted[0].detail.eventType).toBe(InstallerEventType.UNINSTALL_EXTENSION);
    expect(closeSpy).not.toHaveBeenCalled();
  });

  describe('handleUpdateToReleaseClick', () => {
    it('should emit UPDATE_REPOSITORY action with the selected release', () => {
      const emitted: CustomEvent[] = [];
      component.action.subscribe(e => emitted.push(e));
      component.selectedRelease = 'v2.0.0';
      component.handleUpdateToReleaseClick();
      expect(emitted[0].detail.eventType).toBe(InstallerEventType.UPDATE_REPOSITORY);
      expect(emitted[0].detail.release).toBe('v2.0.0');
    });

    it('should not emit when no release is selected', () => {
      const emitted: CustomEvent[] = [];
      component.action.subscribe(e => emitted.push(e));
      component.selectedRelease = '';
      component.handleUpdateToReleaseClick();
      expect(emitted).toHaveLength(0);
    });
  });

  it('handleEventDetailsClick should dispatch EVENT_DETAILS_OPEN without closing dialog', () => {
    const dispatchSpy = vi.spyOn(document, 'dispatchEvent');
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    setExt({ id: 'my-ext' });
    component.repoCode = 'my-repo';
    component.handleEventDetailsClick();
    expect(dispatchSpy).toHaveBeenCalledWith(expect.objectContaining({ type: 'open-easy-event-details' }));
    expect(closeSpy).not.toHaveBeenCalled();
  });

  describe('availableVersion with no revision', () => {
    it('should return version without revision when revision is undefined', () => {
      setExt({ localRepo: false, version: { available: '3.0.0' }, revision: undefined });
      expect(component.availableVersion).toContain('3.0.0');
    });
  });
});