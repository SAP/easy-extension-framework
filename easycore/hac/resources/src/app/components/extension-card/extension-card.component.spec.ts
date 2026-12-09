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
import { ExtensionCardComponent } from './extension-card.component';
import { createMockExtension } from '../../../test-utils';
import { RunningEventPollerService } from '../../services';
import { Subject } from 'rxjs';

describe('ExtensionCardComponent', () => {
  let component: ExtensionCardComponent;
  let fixture: ComponentFixture<ExtensionCardComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExtensionCardComponent],
      providers: [
        { provide: RunningEventPollerService, useValue: {
          extension$: new Subject(),
          startPolling: jest.fn(),
          stopPolling: jest.fn(),
          get isPolling() { return false; },
          get pollingForId() { return undefined; },
        }},
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ExtensionCardComponent);
    component = fixture.componentInstance;
    component.extension = createMockExtension();
    component.repoCode = 'test-repo';
    fixture.detectChanges(); // triggers ngOnInit which sets liveExtension
  });

  /** Helper: set both extension and liveExtension so getters return the right values */
  function setExt(overrides = {}) {
    const ext = createMockExtension(overrides);
    component.extension = ext;
    component.liveExtension = { ...ext };
    fixture.detectChanges();
  }

  afterEach(() => {
    jest.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  // ---------------------------------------------------------------------------
  // openDetail / closeDetail
  // ---------------------------------------------------------------------------
  describe('detail dialog', () => {
    it('should set showDetail to true on openDetail', () => {
      component.openDetail();
      expect(component.showDetail).toBe(true);
    });

    it('should set showDetail to false on closeDetail', () => {
      component.showDetail = true;
      component.closeDetail();
      expect(component.showDetail).toBe(false);
    });
  });

  // ---------------------------------------------------------------------------
  // eventStatusTitle
  // ---------------------------------------------------------------------------
  describe('eventStatusTitle', () => {
    it('should include the status in the title', () => {
      setExt({ lastEventStatus: 'SUCCESS' });
      expect(component.eventStatusTitle).toContain('SUCCESS');
    });

    it('should include the descriptive prefix', () => {
      setExt({ lastEventStatus: 'FAILED' });
      expect(component.eventStatusTitle).toContain('Last event status on extension was');
    });

    it('should not throw when lastEventStatus is undefined', () => {
      setExt({ lastEventStatus: undefined });
      expect(() => component.eventStatusTitle).not.toThrow();
    });
  });

  // ---------------------------------------------------------------------------
  // DOM: badge titles
  // ---------------------------------------------------------------------------
  describe('badge titles', () => {
    it('orphaned icon should have the full orphaned description as title', () => {
      setExt({ orphaned: true });
      fixture.detectChanges();
      const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--topleft');
      expect(icon.getAttribute('title')).toContain('orphaned');
      expect(icon.getAttribute('title')).toContain('this repository version');
    });

    it('installed icon should have the full installed description as title', () => {
      setExt({ installed: true });
      fixture.detectChanges();
      const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomleft');
      expect(icon.getAttribute('title')).toContain('Extension is installed');
    });

    it('event status icon title should include the status name', () => {
      setExt({ lastEventStatus: 'WARNING' });
      fixture.detectChanges();
      const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomright');
      expect(icon.getAttribute('title')).toContain('WARNING');
    });
  });

  describe('installTooltip', () => {
    it('returns "Update latest" for local+installed', () => {
      setExt({ localRepo: true, installed: true });
      expect(component.installTooltip).toBe('Update latest');
    });

    it('returns version string for remote not-installed', () => {
      setExt({ localRepo: false, installed: false, version: { available: '2.0.0' }, revision: { available: '5' } });
      expect(component.installTooltip).toContain('2.0.0@5');
    });
  });

  describe('progressStyle', () => {
    it('returns Success for SUCCESS', () => {
      setExt({ lastEventStatus: 'SUCCESS' });
      expect(component.progressStyle).toBe('Success');
    });

    it('returns Information for undefined status', () => {
      setExt({ lastEventStatus: undefined });
      expect(component.progressStyle).toBe('Information');
    });
  });

  describe('installedVersionLabel', () => {
    it('returns "Local" for local repo', () => {
      setExt({ localRepo: true });
      expect(component.installedVersionLabel).toBe('Local');
    });

    it('returns version@revision for remote installed', () => {
      setExt({ localRepo: false, installed: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(component.installedVersionLabel).toBe('1.0.0@3');
    });

    it('returns "-" when not installed', () => {
      setExt({ localRepo: false, installed: false });
      expect(component.installedVersionLabel).toBe('-');
    });
  });
  // ---------------------------------------------------------------------------
  describe('isRunning', () => {
    it('should return true when lastEventStatus is RUNNING', () => {
      setExt({ lastEventStatus: 'RUNNING' });
      expect(component.isRunning).toBe(true);
    });

    it('should return false for SUCCESS', () => {
      setExt({ lastEventStatus: 'SUCCESS' });
      expect(component.isRunning).toBe(false);
    });

    it('should return false when lastEventStatus is undefined', () => {
      setExt({ lastEventStatus: undefined });
      expect(component.isRunning).toBe(false);
    });
  });

  // ---------------------------------------------------------------------------
  // eventStatusIcon
  // ---------------------------------------------------------------------------
  describe('eventStatusIcon', () => {
    it('should return "accept" for SUCCESS', () => {
      setExt({ lastEventStatus: 'SUCCESS' });
      expect(component.eventStatusIcon).toBe('accept');
    });

    it('should return "error" for FAILED', () => {
      setExt({ lastEventStatus: 'FAILED' });
      expect(component.eventStatusIcon).toBe('error');
    });

    it('should return "alert" for WARNING', () => {
      setExt({ lastEventStatus: 'WARNING' });
      expect(component.eventStatusIcon).toBe('alert');
    });

    it('should return "synchronize" for RUNNING', () => {
      setExt({ lastEventStatus: 'RUNNING' });
      expect(component.eventStatusIcon).toBe('synchronize');
    });

    it('should return "hint" for an unknown status', () => {
      setExt({ lastEventStatus: 'UNKNOWN' });
      expect(component.eventStatusIcon).toBe('hint');
    });
  });

  // ---------------------------------------------------------------------------
  // DOM: orphaned indicator
  // ---------------------------------------------------------------------------
  describe('orphaned indicator icon', () => {
    it('should render the broken-link icon when orphaned', () => {
      setExt({ orphaned: true });
      fixture.detectChanges();
      const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--topleft');
      expect(icon).toBeTruthy();
      expect(icon.getAttribute('name')).toBe('broken-link');
    });

    it('should NOT render the orphaned icon when not orphaned', () => {
      setExt({ orphaned: false });
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--topleft')).toBeNull();
    });

    it('orphaned icon should have warning colour class', () => {
      setExt({ orphaned: true });
      fixture.detectChanges();
      const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--topleft');
      expect(icon.classList.contains('ext-tile-badge--warning')).toBe(true);
    });
  });

  // ---------------------------------------------------------------------------
  // DOM: installation status icon
  // ---------------------------------------------------------------------------
  describe('installation status icon', () => {
    it('should render the sys-enter-2 icon when installed', () => {
      setExt({ installed: true });
      fixture.detectChanges();
      const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomleft');
      expect(icon).toBeTruthy();
      expect(icon.getAttribute('name')).toBe('sys-enter-2');
    });

    it('should NOT render the installation icon when not installed', () => {
      setExt({ installed: false });
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomleft')).toBeNull();
    });

    it('installation icon should have installed colour class', () => {
      setExt({ installed: true });
      fixture.detectChanges();
      const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomleft');
      expect(icon.classList.contains('ext-tile-badge--installed')).toBe(true);
    });
  });

  // ---------------------------------------------------------------------------
  // DOM: event status icon
  // ---------------------------------------------------------------------------
  describe('event status icon', () => {
    const cases: Array<{ status: string; expectedIcon: string; expectedClass: string }> = [
      { status: 'SUCCESS', expectedIcon: 'accept', expectedClass: 'ext-tile-badge--event-success' },
      { status: 'FAILED',  expectedIcon: 'error',  expectedClass: 'ext-tile-badge--event-failed'  },
      { status: 'WARNING', expectedIcon: 'alert',  expectedClass: 'ext-tile-badge--event-warning' },
    ];

    for (const { status, expectedIcon, expectedClass } of cases) {
      it(`should render icon "${expectedIcon}" with class "${expectedClass}" for status ${status}`, () => {
        setExt({ lastEventStatus: status });
        fixture.detectChanges();
        const icon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomright');
        expect(icon).toBeTruthy();
        expect((icon as any).name).toBe(expectedIcon);
        expect(icon.classList.contains(expectedClass)).toBe(true);
      });
    }

    it('should NOT render the event status icon for RUNNING (progress bar is used instead)', () => {
      setExt({ lastEventStatus: 'RUNNING' });
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomright')).toBeNull();
    });

    it('should NOT render the event status icon when lastEventStatus is undefined', () => {
      setExt({ lastEventStatus: undefined });
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomright')).toBeNull();
    });

    it('event status icon should be distinct from orphaned icon', () => {
      setExt({ orphaned: true, lastEventStatus: 'WARNING' });
      fixture.detectChanges();
      const orphanedIcon = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--topleft');
      const eventIcon    = fixture.nativeElement.querySelector('ui5-icon.ext-tile-badge--bottomright');
      expect(orphanedIcon.getAttribute('name')).toBe('broken-link');
      expect((eventIcon as any).name).toBe('alert');
    });
  });

  // ---------------------------------------------------------------------------
  // DOM: progress bar
  // ---------------------------------------------------------------------------
  describe('progress bar', () => {
    it('should always render the progress indicator', () => {
      setExt({ lastEventStatus: undefined });
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('ui5-progress-indicator')).toBeTruthy();
    });

    it('should be visible (no hidden class) and show value when RUNNING', () => {
      setExt({ lastEventStatus: 'RUNNING', progressPercentage: '60' });
      fixture.detectChanges();
      const bar = fixture.nativeElement.querySelector('ui5-progress-indicator');
      expect(bar.classList.contains('ext-tile-progress--hidden')).toBe(false);
      expect((bar as any).value).toBe(60);
    });

    it('should have hidden class when not RUNNING', () => {
      setExt({ lastEventStatus: 'SUCCESS' });
      fixture.detectChanges();
      const bar = fixture.nativeElement.querySelector('ui5-progress-indicator');
      expect(bar.classList.contains('ext-tile-progress--hidden')).toBe(true);
    });

    it('should have hidden class when lastEventStatus is undefined', () => {
      setExt({ lastEventStatus: undefined });
      fixture.detectChanges();
      const bar = fixture.nativeElement.querySelector('ui5-progress-indicator');
      expect(bar.classList.contains('ext-tile-progress--hidden')).toBe(true);
    });
  });

  // ---------------------------------------------------------------------------
  // DOM: installed border class
  // ---------------------------------------------------------------------------
  describe('installed border', () => {
    it('should add ext-tile--installed class when installed', () => {
      setExt({ installed: true });
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('.ext-tile').classList.contains('ext-tile--installed')).toBe(true);
    });

    it('should NOT add ext-tile--installed class when not installed', () => {
      setExt({ installed: false });
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('.ext-tile').classList.contains('ext-tile--installed')).toBe(false);
    });
  });

  // ---------------------------------------------------------------------------
  // progressStyle
  // ---------------------------------------------------------------------------
  describe('progressStyle', () => {
    it('should return Information for an unknown or missing status', () => {
      setExt({ lastEventStatus: 'UNKNOWN' });
      expect(component.progressStyle).toBe('Information');
    });

    it('should return Success for SUCCESS status', () => {
      setExt({ lastEventStatus: 'SUCCESS' });
      expect(component.progressStyle).toBe('Success');
    });

    it('should return Error for FAILED status', () => {
      setExt({ lastEventStatus: 'FAILED' });
      expect(component.progressStyle).toBe('Error');
    });

    it('should return Warning for WARNING status', () => {
      setExt({ lastEventStatus: 'WARNING' });
      expect(component.progressStyle).toBe('Warning');
    });
  });

  // ---------------------------------------------------------------------------
  // installedVersionLabel
  // ---------------------------------------------------------------------------
  describe('installedVersionLabel', () => {
    it('should return "Local" for a local repo extension', () => {
      setExt({ localRepo: true });
      expect(component.installedVersionLabel).toBe('Local');
    });

    it('should return the version@revision string when installed on a remote repo', () => {
      setExt({ installed: true, localRepo: false, version: { installed: '1.2.3' }, revision: { installed: '42' } });
      expect(component.installedVersionLabel).toBe('1.2.3@42');
    });

    it('should return "-" when not installed', () => {
      setExt({ installed: false, localRepo: false });
      expect(component.installedVersionLabel).toBe('-');
    });
  });
});
