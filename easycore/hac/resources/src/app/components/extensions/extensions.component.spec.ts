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
import { AppEvent } from '../../constants';
import { EasyEventService, EasyExtensionService, EasyInstallerService, InstallerEventType, PageAddressService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { createMockExtension } from '../../../test-utils';
import { ExtensionsComponent } from './extensions.component';

describe('ExtensionsComponent', () => {
  let fixture: ComponentFixture<ExtensionsComponent>;
  let component: ExtensionsComponent;
  let store: ExtensionStoreService;
  let address: PageAddressService;
  let installer: { installExtension: vi.Mock };
  let extensionService: { getExtensionsForRepository: vi.Mock };

  beforeEach(() => {
    window.history.replaceState(null, '', '/easyhac/extensions/');
    localStorage.clear();
    installer = { installExtension: vi.fn().mockResolvedValue({ eventId: 'event-1' }) };
    extensionService = { getExtensionsForRepository: vi.fn().mockResolvedValue([createMockExtension({ id: 'points', name: 'Points', installed: true })]) };
    TestBed.configureTestingModule({
      imports: [ExtensionsComponent],
      providers: [
        { provide: EasyInstallerService, useValue: installer },
        { provide: EasyExtensionService, useValue: extensionService },
        { provide: EasyEventService, useValue: { getNodeStatusForExtension: vi.fn().mockResolvedValue([]) } },
      ],
    });
    store = TestBed.inject(ExtensionStoreService);
    address = TestBed.inject(PageAddressService);
    store.setExtensions([createMockExtension({ id: 'points', name: 'Points', installed: false }), createMockExtension({ id: 'mails', name: 'Mails' })], 'shop');
    store.setExtensions([createMockExtension({ id: 'points', name: 'Points', installed: false })], 'samples');
    fixture = TestBed.createComponent(ExtensionsComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('repositories', [{ code: 'shop', name: 'Shop', validated: true }, { code: 'samples', name: '', validated: true }]);
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  const shown = () => component.extensions.map(({ repoCode, id }) => `${repoCode}/${id}`);

  it('shows the extensions of all repositories with the names of the repositories', () => {
    expect(shown().sort()).toEqual(['samples/points', 'shop/mails', 'shop/points']);
    expect(component.repositoryNames).toEqual({ shop: 'Shop', samples: 'samples' });
  });

  it('follows the repository and the search of the address', () => {
    address.change({ repository: 'shop' });
    expect(shown().sort()).toEqual(['shop/mails', 'shop/points']);
    address.change({ repository: '', search: 'mails' });
    expect(shown()).toEqual(['shop/mails']);
  });

  it('opens the extension of the named repository', () => {
    address.change({ extension: { repository: 'samples', id: 'points' } });
    expect(component.chosen?.repoCode).toBe('samples');
    address.change({ extension: { repository: 'samples', id: 'mails' } });
    expect(component.chosen).toBeNull();
  });

  it('sends an action to the repository of the open extension and reads only that one again', async () => {
    address.change({ extension: { repository: 'samples', id: 'points' } });
    await component.performAction(new CustomEvent('action', { detail: { extensionId: 'points', eventType: InstallerEventType.INSTALL_EXTENSION } }));
    expect(installer.installExtension.mock.calls[0].slice(0, 2)).toEqual(['samples', 'points']);
    expect(extensionService.getExtensionsForRepository.mock.calls.map(([code]) => code)).toEqual(['samples']);
    expect(store.extensions.filter(({ id }) => id === 'points').map(({ repoCode, installed }) => [repoCode, !!installed]).sort()).toEqual([['samples', true], ['shop', false]]);
    expect(component.busy).toBe(false);
  });

  it('reads a repository again after a dialog has started an action', async () => {
    document.dispatchEvent(new CustomEvent(AppEvent.EXTENSION_REFRESH, { detail: { extensionId: 'points', repoCode: 'shop' } }));
    await vi.waitFor(() => expect(extensionService.getExtensionsForRepository.mock.calls[0]?.[0]).toBe('shop'));
  });

  it('keeps the chosen view in the browser', () => {
    component.show('table');
    expect(TestBed.createComponent(ExtensionsComponent).componentInstance.viewMode).toBe('table');
  });
});
