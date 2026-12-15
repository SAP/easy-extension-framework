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
import { ClusterLogPanelComponent } from './cluster-log-panel.component';

const mockClusterLogData = {
  ADMIN: [
    {
      localEventId: 'local-event-001',
      nodeId: 'node-1',
      nodeType: 'ADMIN',
      nodeName: 'admin-node-1',
      status: 'SUCCESS',
      startedAt: '2026-04-16T10:00:00Z',
      finishedAt: '2026-04-16T10:05:00Z',
      taskLogs: {},
    },
  ],
  PROCESSING: [
    {
      localEventId: 'local-event-002',
      nodeId: 'node-2',
      nodeType: 'PROCESSING',
      nodeName: 'processing-node-1',
      status: 'RUNNING',
      startedAt: '2026-04-16T10:00:00Z',
      finishedAt: null,
      taskLogs: {},
    },
  ],
};

describe('ClusterLogPanelComponent', () => {
  let component: ClusterLogPanelComponent;
  let fixture: ComponentFixture<ClusterLogPanelComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ClusterLogPanelComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(ClusterLogPanelComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('objectKeys()', () => {
    it('should return the keys of an object', () => {
      expect(component.objectKeys({ a: 1, b: 2 })).toEqual(['a', 'b']);
    });

    it('should return an empty array for null input', () => {
      expect(component.objectKeys(null)).toEqual([]);
    });

    it('should return an empty array for undefined input', () => {
      expect(component.objectKeys(undefined)).toEqual([]);
    });
  });

  describe('getNodeTypeStatus()', () => {
    it('should return SUCCESS when all nodes have SUCCESS status', () => {
      const nodes = [{ status: 'SUCCESS' }, { status: 'SUCCESS' }];
      expect(component.getNodeTypeStatus(nodes)).toBe('SUCCESS');
    });

    it('should return FAILED when any node has FAILED status', () => {
      const nodes = [{ status: 'SUCCESS' }, { status: 'FAILED' }, { status: 'SUCCESS' }];
      expect(component.getNodeTypeStatus(nodes)).toBe('FAILED');
    });

    it('should return last non-SUCCESS status when no FAILED node', () => {
      const nodes = [{ status: 'SUCCESS' }, { status: 'RUNNING' }];
      expect(component.getNodeTypeStatus(nodes)).toBe('RUNNING');
    });
  });

  describe('rendering', () => {
    it('should show loading message when clusterLogData is null', () => {
      fixture.componentRef.setInput('clusterLogData', null);
      fixture.detectChanges();

      const el: HTMLElement = fixture.nativeElement;
      expect(el.textContent).toContain('Preparing to process event');
    });

    it('should render node-type tabs when clusterLogData is provided', () => {
      fixture.componentRef.setInput('clusterLogData', mockClusterLogData);
      fixture.detectChanges();

      const el: HTMLElement = fixture.nativeElement;
      const tabs = el.querySelectorAll('ui5-tab');
      expect(tabs.length).toBeGreaterThanOrEqual(2);
    });

    it('should render node-log-detail for each node', () => {
      fixture.componentRef.setInput('clusterLogData', mockClusterLogData);
      fixture.detectChanges();

      const el: HTMLElement = fixture.nativeElement;
      const details = el.querySelectorAll('app-node-log-detail');
      expect(details.length).toBe(2);
    });
  });
});
