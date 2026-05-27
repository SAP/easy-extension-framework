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
import { EasyEventDetailsComponent } from './easy-event-details.component';
import { EasyEventService } from '../../services';

const mockEventData = {
  eventId: 'evt-1',
  extensionId: 'ext-1',
  repository: 'repo-1',
  type: 'INSTALL_EXTENSION',
  status: 'SUCCESS',
  startedAt: '2026-01-01T00:00:00Z',
  finishedAt: '2026-01-01T00:01:00Z',
  userId: 'admin',
};

describe('EasyEventDetailsComponent', () => {
  let component: EasyEventDetailsComponent;
  let fixture: ComponentFixture<EasyEventDetailsComponent>;
  let mockEventService: { getEventDetails: jest.Mock };

  beforeEach(async () => {
    mockEventService = {
      getEventDetails: jest.fn().mockResolvedValue(mockEventData),
    };

    await TestBed.configureTestingModule({
      imports: [EasyEventDetailsComponent],
      providers: [{ provide: EasyEventService, useValue: mockEventService }],
    }).compileComponents();

    fixture = TestBed.createComponent(EasyEventDetailsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should start with the dialog closed', () => {
    expect(component.isOpen).toBe(false);
  });

  it('should start with no event data', () => {
    expect(component.eventData).toBeNull();
  });

  it('should register document event listener on init', () => {
    const addListenerSpy = jest.spyOn(document, 'addEventListener');
    component.ngOnInit();
    expect(addListenerSpy).toHaveBeenCalledWith('open-easy-event-details', expect.any(Function));
    addListenerSpy.mockRestore();
  });

  it('should remove document event listener on destroy', () => {
    const removeListenerSpy = jest.spyOn(document, 'removeEventListener');
    component.ngOnDestroy();
    expect(removeListenerSpy).toHaveBeenCalledWith('open-easy-event-details', expect.any(Function));
    removeListenerSpy.mockRestore();
  });

  describe('handleOpen()', () => {
    it('should open the dialog', async () => {
      const event = new CustomEvent('open-easy-event-details', {
        detail: { repoCode: 'repo-1', extensionId: 'ext-1' },
      });
      await component.handleOpen(event);
      expect(component.isOpen).toBe(true);
    });

    it('should call getEventDetails with the correct arguments', async () => {
      const event = new CustomEvent('open-easy-event-details', {
        detail: { repoCode: 'repo-1', extensionId: 'ext-1' },
      });
      await component.handleOpen(event);
      expect(mockEventService.getEventDetails).toHaveBeenCalledWith(
        'repo-1',
        'ext-1',
        expect.any(String),
        expect.any(Headers)
      );
    });

    it('should populate eventData after successful fetch', async () => {
      const event = new CustomEvent('open-easy-event-details', {
        detail: { repoCode: 'repo-1', extensionId: 'ext-1' },
      });
      await component.handleOpen(event);
      expect(component.eventData).toEqual(mockEventData);
      expect(component.isLoading).toBe(false);
    });

    it('should set headerText from event data', async () => {
      const event = new CustomEvent('open-easy-event-details', {
        detail: { repoCode: 'repo-1', extensionId: 'ext-1' },
      });
      await component.handleOpen(event);
      expect(component.headerText).toContain('evt-1');
      expect(component.headerText).toContain('ext-1');
    });

    it('should set error state when getEventDetails fails', async () => {
      mockEventService.getEventDetails.mockRejectedValue(new Error('Network error'));
      const event = new CustomEvent('open-easy-event-details', {
        detail: { repoCode: 'repo-1', extensionId: 'ext-1' },
      });
      await component.handleOpen(event);

      expect(component.eventData).toBeNull();
      expect(component.eventState).toBe('Error');
      expect(component.headerText).toBe('Error');
      expect(component.isLoading).toBe(false);
    });
  });

  describe('close()', () => {
    it('should close the dialog', () => {
      component.isOpen = true;
      component.close();
      expect(component.isOpen).toBe(false);
    });
  });

  describe('onKeydown()', () => {
    it('should close the dialog on Enter key', () => {
      component.isOpen = true;
      component.onKeydown(new KeyboardEvent('keydown', { key: 'Enter' }));
      expect(component.isOpen).toBe(false);
    });

    it('should not close on other keys', () => {
      component.isOpen = true;
      component.onKeydown(new KeyboardEvent('keydown', { key: 'Escape' }));
      expect(component.isOpen).toBe(true);
    });
  });
});
