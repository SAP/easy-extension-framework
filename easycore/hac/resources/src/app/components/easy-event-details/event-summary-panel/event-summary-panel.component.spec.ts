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
import { EventSummaryPanelComponent } from './event-summary-panel.component';

const mockEventData = {
  eventId: 'event-success-001',
  extensionId: 'demo',
  repository: 'local',
  repositoryRevision: 'abc123def456',
  extensionVersion: '1.0.0',
  type: 'INSTALL_EXTENSION',
  status: 'SUCCESS',
  startedAt: '2026-04-16T10:00:00Z',
  finishedAt: '2026-04-16T10:05:00Z',
  userId: 'admin',
};

describe('EventSummaryPanelComponent', () => {
  let component: EventSummaryPanelComponent;
  let fixture: ComponentFixture<EventSummaryPanelComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EventSummaryPanelComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(EventSummaryPanelComponent);
    component = fixture.componentInstance;
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();
    expect(component).toBeTruthy();
  });

  it('should have colorSchemeByStatus defined', () => {
    expect(component.colorSchemeByStatus).toBeDefined();
    expect(component.colorSchemeByStatus['SUCCESS']).toBeDefined();
  });

  it('should have badgeIconByStatus defined', () => {
    expect(component.badgeIconByStatus).toBeDefined();
    expect(component.badgeIconByStatus['SUCCESS']).toBeDefined();
  });

  it('should render event summary table when eventData is provided', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    const table = el.querySelector('.ev-summary-grid');
    expect(table).not.toBeNull();
  });

  it('should display the event ID', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('event-success-001');
  });

  it('should display the repository name', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('local');
  });

  it('should display repository revision when present', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('abc123def456');
  });

  it('should not display repository revision when absent', () => {
    component.eventData = { ...mockEventData, repositoryRevision: undefined };
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).not.toContain('Repository Revision');
  });

  it('should display extension version when present', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('1.0.0');
  });

  it('should not display extension version row when absent', () => {
    component.eventData = { ...mockEventData, extensionVersion: undefined };
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).not.toContain('Extension Version');
  });

  it('should display the event type', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain(component.formatEventType(mockEventData.type));
  });

  it('should display the event status', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('SUCCESS');
  });

  it('should display start and end times', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain(component.formatDate(mockEventData.startedAt));
    expect(el.textContent).toContain(component.formatDate(mockEventData.finishedAt));
  });

  it('should display the user ID', () => {
    component.eventData = mockEventData;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('admin');
  });
});
