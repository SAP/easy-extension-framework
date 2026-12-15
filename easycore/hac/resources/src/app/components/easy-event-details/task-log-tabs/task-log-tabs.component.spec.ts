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
import { TaskLogTabsComponent } from './task-log-tabs.component';

const mockTaskLogs = {
  VALIDATION: {
    status: 'SUCCESS',
    duration: '1.2s',
    logs: ['Validating extension...', 'Validation completed'],
  },
  EXTENSIONCOPY: {
    status: 'FAILED',
    duration: '0.5s',
    logs: ['Copying files...', 'Error: File not found'],
  },
  LOADBEANS: {
    status: 'RUNNING',
    duration: null,
    logs: null,
  },
};

describe('TaskLogTabsComponent', () => {
  let component: TaskLogTabsComponent;
  let fixture: ComponentFixture<TaskLogTabsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TaskLogTabsComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(TaskLogTabsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('objectKeys()', () => {
    it('should return task keys', () => {
      expect(component.objectKeys({ VALIDATION: {}, EXTENSIONCOPY: {} })).toEqual([
        'VALIDATION',
        'EXTENSIONCOPY',
      ]);
    });

    it('should return empty array for null', () => {
      expect(component.objectKeys(null)).toEqual([]);
    });

    it('should return empty array for undefined', () => {
      expect(component.objectKeys(undefined)).toEqual([]);
    });
  });

  describe('rendering', () => {
    it('should render a tab for each task', () => {
      fixture.componentRef.setInput('taskLogs', mockTaskLogs);
      fixture.detectChanges();

      const el: HTMLElement = fixture.nativeElement;
      const tabs = el.querySelectorAll('ui5-tab');
      expect(tabs.length).toBe(3);
    });

    it('should translate task names via getTaskName()', () => {
      expect(component.getTaskName('VALIDATION')).toBe('Validation');
      expect(component.getTaskName('EXTENSIONCOPY')).toBe('Copy Extension');
      expect(component.getTaskName('LOADBEANS')).toBe('Load Beans');
    });

    it('should show "yet to start" message when logs are null', () => {
      fixture.componentRef.setInput('taskLogs', mockTaskLogs);
      fixture.detectChanges();

      const el: HTMLElement = fixture.nativeElement;
      expect(el.textContent).toContain('Task is yet to start processing');
    });

    it('should render log statements in code blocks', () => {
      fixture.componentRef.setInput('taskLogs', mockTaskLogs);
      fixture.detectChanges();

      const el: HTMLElement = fixture.nativeElement;
      expect(el.textContent).toContain('Validating extension...');
      expect(el.textContent).toContain('Error: File not found');
    });

    it('should render nothing when taskLogs is empty', () => {
      fixture.componentRef.setInput('taskLogs', {});
      fixture.detectChanges();

      const el: HTMLElement = fixture.nativeElement;
      const tabs = el.querySelectorAll('ui5-tab');
      expect(tabs.length).toBe(0);
    });
  });
});
