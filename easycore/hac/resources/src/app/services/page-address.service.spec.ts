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
import { PageAddressService, readAddress } from './page-address.service';

describe('PageAddressService', () => {
  let service: PageAddressService;

  beforeEach(() => {
    window.history.replaceState(null, '', '/easyhac/extensions/?repository=shop');
    service = TestBed.inject(PageAddressService);
  });

  afterEach(() => TestBed.resetTestingModule());

  it('reads what the address shows', () => {
    expect(service.current).toEqual({ repository: 'shop', search: '', extension: null });
    expect(readAddress('?search=a%26b&extension=team%2Fshop%2Fpoints')).toEqual({ repository: '', search: 'a&b', extension: { repository: 'team/shop', id: 'points' } });
  });

  it.each(['?extension=points', '?extension=%2Fpoints', '?extension=shop%2F', '?extension', '?%', ''])('opens no extension for %s', (query) => {
    expect(readAddress(query).extension).toBeNull();
  });

  it('writes a change into the address, and nothing if it stays the same', () => {
    const steps = window.history.length;
    service.change({ extension: { repository: 'shop', id: 'points' }, search: 'ä & ?' });
    expect(readAddress(window.location.search)).toEqual(service.current);
    expect(window.location.pathname).toBe('/easyhac/extensions/');
    service.change({ search: 'ä & ?' });
    expect(window.history.length).toBe(steps + 1);
  });

  it('follows the browser', () => {
    window.history.replaceState(null, '', '/easyhac/extensions/?search=mail');
    window.dispatchEvent(new PopStateEvent('popstate'));
    expect(service.current.search).toBe('mail');
  });

  it('makes links to the pages', () => {
    expect(service.href('repositories')).toBe('/test-context/easyhac/repositories/');
    expect(service.href('extensions', { extension: { repository: 'shop', id: 'points' } })).toBe('/test-context/easyhac/extensions/?extension=shop%2Fpoints');
  });
});
