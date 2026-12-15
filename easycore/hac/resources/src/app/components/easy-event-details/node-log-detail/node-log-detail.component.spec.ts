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
import { NodeLogDetailComponent } from './node-log-detail.component';

const mockLogsByNode = {
  localEventId: 'local-event-001',
  nodeId: 'node-1',
  nodeType: 'ADMIN',
  nodeName: 'admin-node-1',
  status: 'SUCCESS',
  startedAt: '2026-04-16T10:00:00Z',
  finishedAt: '2026-04-16T10:05:00Z',
  taskLogs: {
    VALIDATION: {
      status: 'SUCCESS',
      duration: '1.2s',
      logs: ['Validating extension...', 'Validation completed successfully'],
    },
    EXTENSIONCOPY: {
      status: 'SUCCESS',
      duration: '2.5s',
      logs: ['Copying extension files...', 'Files copied successfully'],
    },
  },
};

describe('NodeLogDetailComponent', () => {
  let component: NodeLogDetailComponent;
  let fixture: ComponentFixture<NodeLogDetailComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [NodeLogDetailComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(NodeLogDetailComponent);
    component = fixture.componentInstance;
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();
    expect(component).toBeTruthy();
  });

  it('should have designByStatus defined', () => {
    expect(component.designByStatus).toBeDefined();
  });

  it('should have colorSchemeByStatus defined', () => {
    expect(component.colorSchemeByStatus).toBeDefined();
  });

  it('should have badgeIconByStatus defined', () => {
    expect(component.badgeIconByStatus).toBeDefined();
  });

  it('should display the local event ID', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('local-event-001');
  });

  it('should display the node ID', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('node-1');
  });

  it('should display the node type', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('ADMIN');
  });

  it('should display the node name', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('admin-node-1');
  });

  it('should display the node status', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('SUCCESS');
  });

  it('should display start and end times', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain(component.formatDate(mockLogsByNode.startedAt));
    expect(el.textContent).toContain(component.formatDate(mockLogsByNode.finishedAt));
  });

  it('should render the task-log-tabs child component', () => {
    component.logsByNode = mockLogsByNode;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    const taskLogTabs = el.querySelector('app-task-log-tabs');
    expect(taskLogTabs).not.toBeNull();
  });
});
