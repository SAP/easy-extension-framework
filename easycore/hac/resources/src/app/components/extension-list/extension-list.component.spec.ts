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
import { ExtensionListComponent } from './extension-list.component';
import { createMockExtensions } from '../../../test-utils';

// ---------------------------------------------------------------------------
// Resize helper — triggers the ResizeObserver callback registered by the
// component, simulating a container height change.
// ---------------------------------------------------------------------------
type ResizeCallback = (entries: ResizeObserverEntry[]) => void;
let capturedCallback: ResizeCallback | null = null;

function simulateResize(height: number): void {
  capturedCallback?.([{ contentRect: { height, width: 800 } } as any]);
}

beforeAll(() => {
  (globalThis as any).ResizeObserver = class {
    constructor(cb: ResizeCallback) { capturedCallback = cb; }
    observe()    { /* no-op */ }
    disconnect() { capturedCallback = null; }
  };
});

afterAll(() => {
  // Restore the global stub from test-setup.ts
  (globalThis as any).ResizeObserver = class {
    observe()    { /* no-op */ }
    disconnect() { /* no-op */ }
  };
});

// ---------------------------------------------------------------------------

describe('ExtensionListComponent', () => {
  let component: ExtensionListComponent;
  let fixture: ComponentFixture<ExtensionListComponent>;

  beforeEach(async () => {
    capturedCallback = null;

    await TestBed.configureTestingModule({
      imports: [ExtensionListComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(ExtensionListComponent);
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
      '[ExtensionList]',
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

  it('should reset to page 0 via ngOnChanges when extensions input changes', () => {
    simulateResize(604);
    component.extensions = createMockExtensions(20);
    component.goToPage(1);
    expect(component.currentPage).toBe(1);

    component.ngOnChanges({
      extensions: { currentValue: createMockExtensions(5), previousValue: [], firstChange: false, isFirstChange: () => false },
    });
    expect(component.currentPage).toBe(0);
  });

  // ---------------------------------------------------------------------------
  // Dynamic page size via ResizeObserver
  // ---------------------------------------------------------------------------
  describe('dynamic pageSize', () => {
    it('should update pageSize when container height changes', () => {
      // 44 (header) + 40 (pagination) + 5 * 52 (rows) = 344 px → 5 rows
      simulateResize(344);
      expect(component.pageSize).toBe(5);
    });

    it('should compute more rows for a taller container', () => {
      // 44 + 40 + 10 * 52 = 604 px → 10 rows
      simulateResize(604);
      expect(component.pageSize).toBe(10);
    });

    it('should not go below MIN_PAGE_SIZE (5) for very small containers', () => {
      simulateResize(50);
      expect(component.pageSize).toBeGreaterThanOrEqual(5);
    });

    it('should reset currentPage to 0 when pageSize changes', () => {
      simulateResize(604); // pageSize → 10
      component.extensions = createMockExtensions(20);
      component.goToPage(1);
      expect(component.currentPage).toBe(1);

      simulateResize(344); // pageSize → 5, triggers reset
      expect(component.currentPage).toBe(0);
    });

    it('should disconnect the observer on destroy', () => {
      component.ngOnDestroy();
      expect(capturedCallback).toBeNull();
    });

    it('falls back to offsetHeight when contentRect.height is undefined', () => {
      Object.defineProperty(component['el'].nativeElement, 'offsetHeight', { value: 604, configurable: true });
      // Pass entry with contentRect undefined so the ?? branch is taken
      capturedCallback?.([{ contentRect: undefined } as any]);
      expect(component.pageSize).toBe(10);
    });
  });

  // ---------------------------------------------------------------------------
  // Pagination behaviour
  // ---------------------------------------------------------------------------
  describe('pagination', () => {
    beforeEach(() => {
      // Fix a known pageSize for deterministic assertions
      simulateResize(604); // → pageSize 10
    });

    it('should default to page 0', () => {
      expect(component.currentPage).toBe(0);
    });

    it('should return correct totalPages', () => {
      component.extensions = createMockExtensions(25);
      expect(component.totalPages).toBe(3);
    });

    it('should return 1 totalPages for fewer items than pageSize', () => {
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
