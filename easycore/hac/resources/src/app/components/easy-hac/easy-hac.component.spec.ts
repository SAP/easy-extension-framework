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
import { TestBed } from '@angular/core/testing';
import { RepositoryService } from '../../services';
import { EasyHacComponent } from './easy-hac.component';

describe('EasyHacComponent', () => {
  afterEach(() => TestBed.resetTestingModule());

  it.each([['extensions', 'Extensions'], ['repositories', 'Repositories'], ['<b>unknown', 'Repositories']])('shows the page %s', (name, heading) => {
    TestBed.configureTestingModule({ providers: [{ provide: RepositoryService, useValue: { getRepositories: vi.fn().mockResolvedValue([]) } }] });
    const fixture = TestBed.createComponent(EasyHacComponent);
    fixture.componentRef.setInput('page', name);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect([...element.querySelectorAll('h1')].map((h1) => h1.textContent)).toEqual([heading]);
    expect([...element.querySelectorAll('[aria-current=page]')].map((link) => link.textContent)).toEqual([heading]);
    expect(document.title).toContain(heading);
    expect(element.querySelector('app-repositories')).toBeTruthy();
  });
});
