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
import { ExtensionTableComponent } from './extension-table.component';
import { createMockExtensions } from '../../../test-utils';

describe('ExtensionTableComponent', () => {
  let component: ExtensionTableComponent;
  let fixture: ComponentFixture<ExtensionTableComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExtensionTableComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(ExtensionTableComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should start with empty extensions', () => {
    expect(component.extensions).toEqual([]);
  });

  it('should accept extensions input and update the list', () => {
    const exts = createMockExtensions(3);
    component.extensions = exts;
    fixture.detectChanges();
    expect(component.extensions).toHaveLength(3);
  });

  it('should log a debug message on extensions change', () => {
    const debugSpy = jest.spyOn(console, 'debug');
    const exts = createMockExtensions(2);
    component.extensions = exts;
    component.ngOnChanges({ extensions: { currentValue: exts, previousValue: [], firstChange: false, isFirstChange: () => false } });
    expect(debugSpy).toHaveBeenCalledWith(
      '[ExtensionTable]',
      expect.stringContaining('Extensions changed'),
      2,
      expect.any(String),
      expect.any(String)
    );
  });

  it('should re-emit action events from child rows', () => {
    const actionSpy = jest.fn();
    component.action.subscribe(actionSpy);
    const event = new CustomEvent('action', { detail: { extensionId: 'ext-1', eventType: 'INSTALL' } });

    component.handleAction(event);

    expect(actionSpy).toHaveBeenCalledWith(event);
  });

  describe('pagination', () => {
    it('should default to page 0', () => {
      expect(component.currentPage).toBe(0);
    });

    it('should have pageSize of 10', () => {
      expect(component.pageSize).toBe(10);
    });

    it('should return correct totalPages', () => {
      component.extensions = createMockExtensions(25);
      expect(component.totalPages).toBe(3);
    });

    it('should return 1 totalPages for fewer than pageSize items', () => {
      component.extensions = createMockExtensions(5);
      expect(component.totalPages).toBe(1);
    });

    it('should return first page of extensions', () => {
      component.extensions = createMockExtensions(15);
      expect(component.pagedExtensions).toHaveLength(10);
    });

    it('should return remaining items on last page', () => {
      component.extensions = createMockExtensions(15);
      component.goToPage(1);
      expect(component.pagedExtensions).toHaveLength(5);
    });

    it('should navigate to next page', () => {
      component.extensions = createMockExtensions(25);
      component.goToPage(1);
      expect(component.currentPage).toBe(1);
    });

    it('should not navigate below page 0', () => {
      component.extensions = createMockExtensions(25);
      component.goToPage(-1);
      expect(component.currentPage).toBe(0);
    });

    it('should not navigate beyond last page', () => {
      component.extensions = createMockExtensions(25);
      component.goToPage(5);
      expect(component.currentPage).toBe(0);
    });

    it('should reset to page 0 when extensions change', () => {
      component.extensions = createMockExtensions(25);
      component.goToPage(2);
      expect(component.currentPage).toBe(2);

      const newExts = createMockExtensions(5);
      component.ngOnChanges({ extensions: { currentValue: newExts, previousValue: [], firstChange: false, isFirstChange: () => false } });
      expect(component.currentPage).toBe(0);
    });
  });
});
