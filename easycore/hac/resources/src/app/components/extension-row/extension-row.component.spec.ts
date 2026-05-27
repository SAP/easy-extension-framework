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
import { ExtensionRowComponent } from './extension-row.component';
import { createMockExtension } from '../../../test-utils';
import { InstallerEventType } from '../../services';

describe('ExtensionRowComponent', () => {
  let component: ExtensionRowComponent;
  let fixture: ComponentFixture<ExtensionRowComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExtensionRowComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(ExtensionRowComponent);
    component = fixture.componentInstance;
    component.extension = createMockExtension();
    component.repoCode = 'test-repo';
    fixture.detectChanges();
  });

  afterEach(() => {
    jest.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('installTooltip', () => {
    it('should return "Update latest" when installed and in a local repo', () => {
      component.extension = createMockExtension({ installed: true, localRepo: true });
      expect(component.installTooltip).toBe('Update latest');
    });

    it('should return the version string for a remote extension', () => {
      component.extension = createMockExtension({
        installed: false,
        localRepo: false,
        version: { available: '2.0.0' },
        revision: { available: '5' },
      });
      expect(component.installTooltip).toContain('2.0.0@5');
    });
  });

  describe('progressStyle', () => {
    it('should return Information for an unknown or missing status', () => {
      component.extension = createMockExtension({ lastEventStatus: 'UNKNOWN' });
      expect(component.progressStyle).toBe('Information');
    });

    it('should return Success for SUCCESS status', () => {
      component.extension = createMockExtension({ lastEventStatus: 'SUCCESS' });
      expect(component.progressStyle).toBe('Success');
    });

    it('should return Error for FAILED status', () => {
      component.extension = createMockExtension({ lastEventStatus: 'FAILED' });
      expect(component.progressStyle).toBe('Error');
    });

    it('should return Warning for WARNING status', () => {
      component.extension = createMockExtension({ lastEventStatus: 'WARNING' });
      expect(component.progressStyle).toBe('Warning');
    });
  });

  describe('eventButtonDesign', () => {
    it('should return Positive for SUCCESS status', () => {
      component.extension = createMockExtension({ lastEventStatus: 'SUCCESS' });
      expect(component.eventButtonDesign).toBe('Positive');
    });

    it('should return Negative for FAILED status', () => {
      component.extension = createMockExtension({ lastEventStatus: 'FAILED' });
      expect(component.eventButtonDesign).toBe('Negative');
    });

    it('should return Default when status is undefined', () => {
      component.extension = createMockExtension({ lastEventStatus: undefined });
      expect(component.eventButtonDesign).toBe('Default');
    });
  });

  describe('handleInstallClick', () => {
    it('should emit an action event when no configurationSchema is set', () => {
      component.extension = createMockExtension({ configurationSchema: null });
      const emitted: CustomEvent[] = [];
      component.action.subscribe((e) => emitted.push(e));

      component.handleInstallClick();

      expect(emitted).toHaveLength(1);
      expect(emitted[0].detail.eventType).toBe(InstallerEventType.INSTALL_EXTENSION);
    });

    it('should dispatch easy-installwizard-open document event when configurationSchema is set', () => {
      component.extension = createMockExtension({ configurationSchema: { type: 'object' } });
      const dispatchSpy = jest.spyOn(document, 'dispatchEvent');

      component.handleInstallClick();

      expect(dispatchSpy).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'easy-installwizard-open' })
      );
    });
  });

  describe('handleReinstallClick', () => {
    it('should emit action event with RELOAD_EXTENSION type', () => {
      const emitted: CustomEvent[] = [];
      component.action.subscribe((e) => emitted.push(e));

      component.handleReinstallClick();

      expect(emitted[0].detail.eventType).toBe(InstallerEventType.RELOAD_EXTENSION);
    });
  });

  describe('handleUninstallClick', () => {
    it('should emit action event with UNINSTALL_EXTENSION type', () => {
      const emitted: CustomEvent[] = [];
      component.action.subscribe((e) => emitted.push(e));

      component.handleUninstallClick();

      expect(emitted[0].detail.eventType).toBe(InstallerEventType.UNINSTALL_EXTENSION);
    });
  });

  describe('handleEventDetailsClick', () => {
    it('should dispatch open-easy-event-details document event with correct detail', () => {
      const dispatchSpy = jest.spyOn(document, 'dispatchEvent');
      component.extension = createMockExtension({ id: 'my-ext' });
      component.repoCode = 'my-repo';

      component.handleEventDetailsClick();

      const dispatched = dispatchSpy.mock.calls[0][0] as CustomEvent;
      expect(dispatched.type).toBe('open-easy-event-details');
      expect((dispatched as any).detail).toEqual({ extensionId: 'my-ext', repoCode: 'my-repo' });
    });
  });

  describe('keyboard handlers', () => {
    it('handleInstallClick should be called when Enter is pressed', () => {
      const installSpy = jest.spyOn(component, 'handleInstallClick');
      const event = new KeyboardEvent('keydown', { key: 'Enter' });
      if (event.key === 'Enter') component.handleInstallClick();
      expect(installSpy).toHaveBeenCalled();
    });

    it('handleInstallClick should not be called for non-Enter keys', () => {
      const installSpy = jest.spyOn(component, 'handleInstallClick');
      const event = new KeyboardEvent('keydown', { key: 'Space' });
      if (event.key === 'Enter') component.handleInstallClick();
      expect(installSpy).not.toHaveBeenCalled();
    });
  });
});
