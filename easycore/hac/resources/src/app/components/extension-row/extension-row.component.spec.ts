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
import { Subject } from 'rxjs';
import { ExtensionRowComponent } from './extension-row.component';
import { PageAddressService, RunningEventPollerService } from '../../services';
import { Extension } from '../../models';
import { createMockExtension } from '../../../test-utils';

describe('ExtensionRowComponent', () => {
  let component: ExtensionRowComponent;
  let fixture: ComponentFixture<ExtensionRowComponent>;

  const pollerExtension$ = new Subject<Extension>();
  const mockPoller = {
    extension$: pollerExtension$.asObservable(),
    startPolling: vi.fn(),
    stopPolling: vi.fn(),
    get pollingForId() { return undefined; },
  };

  /** Set extension on both input and liveExtension (getters use liveExtension). */
  function setExt(ext: Extension) {
    component.extension = ext;
    component.liveExtension = ext;
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExtensionRowComponent],
      providers: [
        { provide: RunningEventPollerService, useValue: mockPoller },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ExtensionRowComponent);
    component = fixture.componentInstance;
    component.extension = createMockExtension();
    component.repoCode = 'test-repo';
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('opens the details through the address', () => {
    const address = TestBed.inject(PageAddressService);
    vi.spyOn(address, 'change').mockImplementation(() => {});
    fixture.nativeElement.querySelector('.ext-row').click();
    expect(address.change).toHaveBeenCalledWith({ extension: { repository: 'test-repo', id: component.extension.id } });
  });

  describe('installTooltip', () => {
    it('should return "Update latest" when installed and in a local repo', () => {
      setExt(createMockExtension({ installed: true, localRepo: true }));
      expect(component.installTooltip).toBe('Update latest');
    });

    it('should return the version string for a remote extension', () => {
      setExt(createMockExtension({
        installed: false,
        localRepo: false,
        version: { available: '2.0.0' },
        revision: { available: '5' },
      }));
      expect(component.installTooltip).toContain('2.0.0@5');
    });
  });

  describe('progressStyle', () => {
    it('should return Information for an unknown or missing status', () => {
      setExt(createMockExtension({ lastEventStatus: 'UNKNOWN' }));
      expect(component.progressStyle).toBe('Information');
    });

    it('should return Success for SUCCESS status', () => {
      setExt(createMockExtension({ lastEventStatus: 'SUCCESS' }));
      expect(component.progressStyle).toBe('Success');
    });

    it('should return Error for FAILED status', () => {
      setExt(createMockExtension({ lastEventStatus: 'FAILED' }));
      expect(component.progressStyle).toBe('Error');
    });

    it('should return Warning for WARNING status', () => {
      setExt(createMockExtension({ lastEventStatus: 'WARNING' }));
      expect(component.progressStyle).toBe('Warning');
    });
  });

  describe('eventButtonDesign', () => {
    it('should return Positive for SUCCESS status', () => {
      setExt(createMockExtension({ lastEventStatus: 'SUCCESS' }));
      expect(component.eventButtonDesign).toBe('Positive');
    });

    it('should return Negative for FAILED status', () => {
      setExt(createMockExtension({ lastEventStatus: 'FAILED' }));
      expect(component.eventButtonDesign).toBe('Negative');
    });

    it('should return Default when status is undefined', () => {
      setExt(createMockExtension({ lastEventStatus: undefined }));
      expect(component.eventButtonDesign).toBe('Default');
    });
  });
});
