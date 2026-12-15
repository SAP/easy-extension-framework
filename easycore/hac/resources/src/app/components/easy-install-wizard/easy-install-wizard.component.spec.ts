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
import { EasyInstallWizardComponent } from './easy-install-wizard.component';

describe('EasyInstallWizardComponent', () => {
  let component: EasyInstallWizardComponent;
  let fixture: ComponentFixture<EasyInstallWizardComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EasyInstallWizardComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(EasyInstallWizardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.clearAllTimers();
    TestBed.resetTestingModule();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should start with the dialog closed', () => {
    expect(component.isOpen).toBe(false);
  });

  it('should start at step 0', () => {
    expect(component.currentStep).toBe(0);
  });

  it('should have 2 total steps', () => {
    expect(component.totalSteps).toBe(2);
  });

  describe('next()', () => {
    it('should advance to the next step', () => {
      component.next();
      expect(component.currentStep).toBe(1);
    });

    it('should not go beyond totalSteps - 1', () => {
      component.currentStep = component.totalSteps - 1;
      component.next();
      expect(component.currentStep).toBe(component.totalSteps - 1);
    });
  });

  describe('back()', () => {
    it('should go to the previous step', () => {
      component.currentStep = 1;
      component.back();
      expect(component.currentStep).toBe(0);
    });

    it('should not go below 0', () => {
      component.currentStep = 0;
      component.back();
      expect(component.currentStep).toBe(0);
    });
  });

  describe('close()', () => {
    it('should close the dialog', () => {
      component.isOpen = true;
      component.close();
      expect(component.isOpen).toBe(false);
    });
  });

  describe('handleOpen()', () => {
    const extension = { id: 'ext-1', name: 'My Extension', configurationSchema: {} };

    it('should open the dialog and set the extension', () => {
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [extension] },
      });
      component.handleOpen(event);

      expect(component.isOpen).toBe(true);
      expect(component.extension).toEqual(extension);
    });

    it('should reset to step 0 when opened', () => {
      component.currentStep = 1;
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [extension] },
      });
      component.handleOpen(event);

      expect(component.currentStep).toBe(0);
    });

    it('should set the eventType from the event detail', () => {
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [extension], eventType: 'INSTALL_EXTENSION' },
      });
      component.handleOpen(event);
      expect(component.eventType).toBe('INSTALL_EXTENSION');
    });

    it('should log error and not open when extension is not found', () => {
      const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'missing', extensions: [] },
      });
      component.handleOpen(event);

      expect(component.isOpen).toBe(false);
      expect(errorSpy).toHaveBeenCalled();
      errorSpy.mockRestore();
    });
  });

  describe('initEditor() via setTimeout', () => {
    it('does nothing when editor_holder element is absent', () => {
      vi.useFakeTimers();
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [{ id: 'ext-1', name: 'Ext', configurationSchema: {} }] },
      });
      component.handleOpen(event);
      expect(() => vi.runAllTimers()).not.toThrow();
      vi.useRealTimers();
    });

    it('does not throw when editor_holder is present', () => {
      vi.useFakeTimers();
      const holder = document.createElement('div');
      holder.id = 'editor_holder';
      document.body.appendChild(holder);

      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [{ id: 'ext-1', name: 'Ext', configurationSchema: { type: 'object' } }] },
      });
      component.handleOpen(event);
      // JSONEditor is not available in jsdom — just verify it doesn't crash the component
      expect(() => vi.runAllTimers()).not.toThrow();

      holder.remove();
      vi.useRealTimers();
    });
  });

  describe('install()', () => {
    it('should dispatch easy-refresh-extension and close the dialog', () => {
      const dispatchSpy = vi.spyOn(document, 'dispatchEvent');
      component.isOpen = true;

      component.install();

      expect(dispatchSpy).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'easy-refresh-extension' })
      );
      expect(component.isOpen).toBe(false);
    });
  });
});
