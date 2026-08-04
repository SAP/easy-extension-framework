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
import { ExtensionGridComponent } from './extension-grid.component';
import { createMockExtensions } from '../../../test-utils';

describe('ExtensionGridComponent', () => {
  let component: ExtensionGridComponent;
  let fixture: ComponentFixture<ExtensionGridComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExtensionGridComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(ExtensionGridComponent);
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

  it('should accept extensions input and render all of them', () => {
    component.extensions = createMockExtensions(15);
    fixture.detectChanges();
    expect(component.extensions).toHaveLength(15);
  });

  it('should re-emit action events from child cards', () => {
    const actionSpy = jest.fn();
    component.action.subscribe(actionSpy);
    const event = new CustomEvent('action', { detail: { extensionId: 'ext-1', eventType: 'INSTALL' } });
    component.handleAction(event);
    expect(actionSpy).toHaveBeenCalledWith(event);
  });

  it('should have no pagination', () => {
    component.extensions = createMockExtensions(50);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.pagination-bar')).toBeNull();
  });
});
