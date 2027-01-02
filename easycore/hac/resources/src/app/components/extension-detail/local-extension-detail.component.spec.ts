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
import { LocalExtensionDetailComponent } from './local-extension-detail.component';
import { createMockExtension } from '../../../test-utils';
import { EasyExtensionService, InstallerEventType, RunningEventPollerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { BehaviorSubject, Subject } from 'rxjs';

describe('LocalExtensionDetailComponent', () => {
  let component: LocalExtensionDetailComponent;
  let fixture: ComponentFixture<LocalExtensionDetailComponent>;

  function triggerChanges() {
    component.ngOnChanges({
      extension: { currentValue: component.extension, previousValue: undefined, firstChange: true, isFirstChange: () => true },
      open: { currentValue: component.open, previousValue: undefined, firstChange: true, isFirstChange: () => true },
    });
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LocalExtensionDetailComponent],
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

    fixture = TestBed.createComponent(LocalExtensionDetailComponent);
    component = fixture.componentInstance;
    component.extension = createMockExtension({ localRepo: true });
    component.repoCode = 'local-repo';
    component.open = true;
    triggerChanges();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  function setExt(overrides = {}) {
    const ext = createMockExtension({ localRepo: true, ...overrides });
    component.extension = ext;
    component.liveExtension = { ...ext };
  }

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('emits close event on handleClose', () => {
    const closeSpy = vi.fn();
    component.close.subscribe(closeSpy);
    component.handleClose();
    expect(closeSpy).toHaveBeenCalled();
  });

  describe('handleInstallClick (sync)', () => {
    it('emits INSTALL_EXTENSION when no schema', () => {
      setExt({ configurationSchema: null });
      const emitted: CustomEvent[] = [];
      component.action.subscribe(e => emitted.push(e));
      component.handleInstallClick();
      expect(emitted[0].detail.eventType).toBe(InstallerEventType.INSTALL_EXTENSION);
    });

    it('does NOT close dialog after sync', () => {
      setExt({ configurationSchema: null });
      const closeSpy = vi.fn();
      component.close.subscribe(closeSpy);
      component.handleInstallClick();
      expect(closeSpy).not.toHaveBeenCalled();
    });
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
    setExt({ id: 'local-ext' });
    component.repoCode = 'local-repo';
    component.handleEventDetailsClick();
    expect(dispatchSpy).toHaveBeenCalledWith(expect.objectContaining({ type: 'open-easy-event-details' }));
    expect(closeSpy).not.toHaveBeenCalled();
  });
});
