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
import { CoreExtensionDetailComponent } from './core-extension-detail.component';
import { createMockExtension } from '../../../test-utils';
import { EasyExtensionService, InstallerEventType, RunningEventPollerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { BehaviorSubject, Subject } from 'rxjs';

describe('CoreExtensionDetailComponent', () => {
  let component: CoreExtensionDetailComponent;
  let fixture: ComponentFixture<CoreExtensionDetailComponent>;

  function triggerChanges() {
    component.ngOnChanges({
      extension: { currentValue: component.extension, previousValue: undefined, firstChange: true, isFirstChange: () => true },
      open: { currentValue: component.open, previousValue: undefined, firstChange: true, isFirstChange: () => true },
    });
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CoreExtensionDetailComponent],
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

    fixture = TestBed.createComponent(CoreExtensionDetailComponent);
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
    it('returns "Local" for local repo', () => {
      setExt({ localRepo: true });
      expect(component.availableVersion).toBe('Local');
    });

    it('returns version@revision for remote extension', () => {
      setExt({ localRepo: false, version: { available: '2.0.0' }, revision: { available: '5' } });
      expect(component.availableVersion).toBe('2.0.0@5');
    });

    it('returns "-" when no version available', () => {
      setExt({ localRepo: false, version: undefined, revision: undefined });
      expect(component.availableVersion).toBe('-');
    });

    it('returns version without revision when revision is undefined', () => {
      setExt({ localRepo: false, version: { available: '3.0.0' }, revision: undefined });
      expect(component.availableVersion).toContain('3.0.0');
    });
  });

  describe('installedVersion', () => {
    it('returns "Local" for local repo', () => {
      setExt({ localRepo: true, installed: true });
      expect(component.installedVersion).toBe('Local');
    });

    it('returns version@revision when installed', () => {
      setExt({ localRepo: false, installed: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(component.installedVersion).toBe('1.0.0@3');
    });

    it('returns "-" when not installed', () => {
      setExt({ localRepo: false, installed: false });
      expect(component.installedVersion).toBe('-');
    });
  });

  it('should emit close event on handleClose', () => {
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleClose();
    expect(closeSpy).toHaveBeenCalled();
  });

  describe('handleInstallClick', () => {
    it('emits action with INSTALL_EXTENSION when no schema', () => {
      setExt({ configurationSchema: null });
      const emitted: CustomEvent[] = [];
      component.action.subscribe(e => emitted.push(e));
      component.handleInstallClick();
      expect(emitted[0].detail.eventType).toBe(InstallerEventType.INSTALL_EXTENSION);
    });

    it('dispatches easy-installwizard-open when schema present', () => {
      setExt({ configurationSchema: { type: 'object' } });
      const dispatchSpy = vi.spyOn(document, 'dispatchEvent');
      component.handleInstallClick();
      expect(dispatchSpy).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'easy-installwizard-open' })
      );
    });

    it('does NOT close dialog after install (dialog stays open to show progress)', () => {
      setExt({ configurationSchema: null });
      const closeSpy = vi.fn();
      component.close.subscribe(closeSpy);
      component.handleInstallClick();
      expect(closeSpy).not.toHaveBeenCalled();
    });
  });

  it('asks before RELOAD_EXTENSION, without closing or starting it', () => {
    const questions: any[] = [];
    const listener = (e: Event) => questions.push((e as CustomEvent).detail);
    document.addEventListener('easy-extension-question-open', listener);
    const emitted: CustomEvent[] = [];
    component.action.subscribe(e => emitted.push(e));
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.repoCode = 'my-repo';
    component.handleReloadClick();
    document.removeEventListener('easy-extension-question-open', listener);
    expect(questions).toEqual([expect.objectContaining({ repoCode: 'my-repo', eventType: InstallerEventType.RELOAD_EXTENSION })]);
    expect(emitted).toEqual([]);
    expect(closeSpy).not.toHaveBeenCalled();
  });

  it('asks before UNINSTALL_EXTENSION, without closing or starting it', () => {
    const questions: any[] = [];
    const listener = (e: Event) => questions.push((e as CustomEvent).detail);
    document.addEventListener('easy-extension-question-open', listener);
    const emitted: CustomEvent[] = [];
    component.action.subscribe(e => emitted.push(e));
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.repoCode = 'my-repo';
    component.handleUninstallClick();
    document.removeEventListener('easy-extension-question-open', listener);
    expect(questions).toEqual([expect.objectContaining({ repoCode: 'my-repo', eventType: InstallerEventType.UNINSTALL_EXTENSION })]);
    expect(emitted).toEqual([]);
    expect(closeSpy).not.toHaveBeenCalled();
  });

  it('handleEventDetailsClick dispatches EVENT_DETAILS_OPEN without closing dialog', () => {
    const dispatchSpy = vi.spyOn(document, 'dispatchEvent');
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    setExt({ id: 'my-ext' });
    component.repoCode = 'my-repo';
    component.handleEventDetailsClick();
    expect(dispatchSpy).toHaveBeenCalledWith(expect.objectContaining({ type: 'open-easy-event-details' }));
    expect(closeSpy).not.toHaveBeenCalled();
  });
});
