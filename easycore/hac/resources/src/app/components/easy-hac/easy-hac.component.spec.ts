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
import { EasyHacComponent } from './easy-hac.component';

describe('EasyHacComponent', () => {
  let component: EasyHacComponent;
  let fixture: ComponentFixture<EasyHacComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EasyHacComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(EasyHacComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should render the content wrapper with the correct id and class', () => {
    const el: HTMLElement = fixture.nativeElement;
    const container = el.querySelector('#content');
    expect(container).toBeTruthy();
    expect(container?.classList).toContain('fd-container');
    expect(container?.classList).toContain('prepend-top');
  });
});
