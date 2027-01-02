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
import { RepositoryComponent } from './repository.component';
import { EasyEventService, EasyExtensionService, EasyInstallerService, InstallerEventType } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { Extension } from '../../models';
import { AppEvent } from '../../constants';
import { createMockExtension, createMockExtensions } from '../../../test-utils';

describe('RepositoryComponent', () => {
  let component: RepositoryComponent;
  let fixture: ComponentFixture<RepositoryComponent>;
  let mockExtService: { getExtensionsForRepository: vi.Mock };
  let mockInstallerService: {
    installExtension: vi.Mock;
    updateRepositoryToRelease: vi.Mock;
    reinstallExtension: vi.Mock;
    uninstallExtension: vi.Mock;
    processRepository: vi.Mock;
  };
  let mockEventService: { getEvent: vi.Mock };
  let store: ExtensionStoreService;

  beforeEach(async () => {
    mockExtService = { getExtensionsForRepository: vi.fn().mockResolvedValue([]) };
    mockInstallerService = {
      installExtension: vi.fn().mockResolvedValue({ eventId: 'evt-1' }),
      updateRepositoryToRelease: vi.fn().mockResolvedValue({ eventId: 'evt-update' }),
      reinstallExtension: vi.fn().mockResolvedValue({ eventId: 'evt-2' }),
      uninstallExtension: vi.fn().mockResolvedValue({}),
      processRepository: vi.fn().mockResolvedValue({ eventId: 'evt-all', message: 'ok' }),
    };
    mockEventService = { getEvent: vi.fn().mockResolvedValue({ eventId: 'evt-all', status: 'SUCCESS' }) };

    await TestBed.configureTestingModule({
      imports: [RepositoryComponent],
      providers: [
        { provide: EasyExtensionService, useValue: mockExtService },
        { provide: EasyInstallerService, useValue: mockInstallerService },
        { provide: EasyEventService, useValue: mockEventService },
        ExtensionStoreService,
      ],
    }).compileComponents();

    store = TestBed.inject(ExtensionStoreService);
    fixture = TestBed.createComponent(RepositoryComponent);
    component = fixture.componentInstance;
    component.repoCode = 'test-repo';
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should call getExtensionsForRepository on init', async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    expect(mockExtService.getExtensionsForRepository).toHaveBeenCalledWith(
      'test-repo',
      expect.any(String),
      expect.any(Headers)
    );
  });

  it('should store loaded extensions in ExtensionStoreService', async () => {
    const exts = createMockExtensions(2, { repoCode: 'test-repo' });
    mockExtService.getExtensionsForRepository.mockResolvedValue(exts);
    fixture.detectChanges();
    await fixture.whenStable();

    expect(store.extensions).toHaveLength(2);
  });

  it('filterValueChanged should update the filter without errors', () => {
    fixture.detectChanges();
    const input = { value: 'search-term' } as HTMLInputElement;
    const event = { target: input } as unknown as Event;
    expect(() => component.filterValueChanged(event)).not.toThrow();
  });

  describe('performAction', () => {
    beforeEach(() => {
      fixture.detectChanges();
    });

    it('should call installExtension for INSTALL_EXTENSION event type', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.INSTALL_EXTENSION },
      });
      await component.performAction(event);
      expect(mockInstallerService.installExtension).toHaveBeenCalledWith(
        'test-repo', 'ext-1', undefined, expect.any(String), expect.any(Headers)
      );
    });

    it('should call reinstallExtension for RELOAD_EXTENSION event type', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.RELOAD_EXTENSION },
      });
      await component.performAction(event);
      expect(mockInstallerService.reinstallExtension).toHaveBeenCalledWith(
        'test-repo', 'ext-1', expect.any(String), expect.any(Headers)
      );
    });

    it('should call uninstallExtension for UNINSTALL_EXTENSION event type', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.UNINSTALL_EXTENSION },
      });
      await component.performAction(event);
      expect(mockInstallerService.uninstallExtension).toHaveBeenCalledWith(
        'test-repo', 'ext-1', expect.any(String), expect.any(Headers)
      );
    });

    it('should set busy=false after action completes', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: InstallerEventType.UNINSTALL_EXTENSION },
      });
      await component.performAction(event);
      expect(component.busy).toBe(false);
    });
  });

  describe('change of the release', () => {
    const change = () => component.performAction(new CustomEvent('action', {
      detail: { extensionId: 'ext-1', eventType: InstallerEventType.UPDATE_REPOSITORY, release: 'v2' },
    }));

    beforeEach(() => fixture.detectChanges());
    afterEach(() => vi.useRealTimers());

    it('installs the extension from the release, because a reload keeps the installed code', async () => {
      await change();
      expect(mockInstallerService.updateRepositoryToRelease).toHaveBeenCalledWith('test-repo', 'v2', expect.any(String), expect.any(Headers));
      expect(mockInstallerService.installExtension).toHaveBeenCalledWith('test-repo', 'ext-1', undefined, expect.any(String), expect.any(Headers));
      expect(mockInstallerService.reinstallExtension).not.toHaveBeenCalled();
    });

    it('waits until all nodes have updated the repository', async () => {
      vi.useFakeTimers();
      mockEventService.getEvent
        .mockResolvedValueOnce({ status: 'RUNNING' })
        .mockRejectedValueOnce(new Error('busy'))
        .mockResolvedValueOnce({ status: 'SUCCESS' });
      const done = change();
      await vi.advanceTimersByTimeAsync(1_500);
      expect(mockInstallerService.installExtension).not.toHaveBeenCalled();
      await vi.advanceTimersByTimeAsync(1_000);
      await done;
      expect(mockInstallerService.installExtension).toHaveBeenCalledTimes(1);
    });

    it('installs nothing if the repository could not be updated', async () => {
      mockEventService.getEvent.mockResolvedValue({ status: 'FAILED' });
      await change();
      expect(mockInstallerService.installExtension).not.toHaveBeenCalled();
      expect(component.busy).toBe(false);
    });

    it('asks for the settings of the new release', async () => {
      const extension = createMockExtension({ repoCode: 'test-repo', id: 'ext-1', configurationSchema: { type: 'object' } });
      mockExtService.getExtensionsForRepository.mockResolvedValue([extension]);
      const opened = vi.fn();
      document.addEventListener(AppEvent.INSTALL_WIZARD_OPEN, opened);
      await change();
      document.removeEventListener(AppEvent.INSTALL_WIZARD_OPEN, opened);
      expect(opened.mock.calls[0][0].detail).toMatchObject({ extensionId: 'ext-1', repoCode: 'test-repo' });
      expect(mockInstallerService.installExtension).not.toHaveBeenCalled();
    });
  });

  describe('view toggle', () => {
    beforeEach(() => {
      fixture.detectChanges();
    });

    it('should default to grid view', () => {
      expect(component.viewMode).toBe('grid');
    });

    it('should switch to grid view', () => {
      component.viewMode = 'grid';
      expect(component.viewMode).toBe('grid');
    });

    it('should switch back to table view from grid', () => {
      component.viewMode = 'grid';
      component.viewMode = 'table';
      expect(component.viewMode).toBe('table');
    });
  });

  describe('filterExtensions', () => {
    beforeEach(() => fixture.detectChanges());

    it('passes all extensions when filter is 3 chars or fewer', () => {
      const exts = createMockExtensions(3);
      const input = { value: 'ab' } as HTMLInputElement;
      component.filterValueChanged({ target: input } as unknown as Event);
      exts.forEach(e => {
        expect((component as any).filterExtensions(e, 'ab')).toBe(true);
      });
    });

    it('matches by name', () => {
      const ext = createMockExtension({ name: 'Payment Gateway' });
      expect((component as any).filterExtensions(ext, 'payment')).toBe(true);
      expect((component as any).filterExtensions(ext, 'nope12')).toBe(false);
    });

    it('matches by description', () => {
      const ext = createMockExtension({ description: 'Real-time analytics' });
      expect((component as any).filterExtensions(ext, 'real-ti')).toBe(true);
    });

    it('matches by tag', () => {
      const ext = createMockExtension({ tags: ['finance', 'currency'] });
      expect((component as any).filterExtensions(ext, 'financ')).toBe(true);
    });

    it('matches by author', () => {
      const ext = createMockExtension({ authors: ['Alice Smith'] });
      expect((component as any).filterExtensions(ext, 'alice ')).toBe(true);
    });
  });

  describe('performAction error handling', () => {
    beforeEach(() => fixture.detectChanges());

    it('rejects for unknown event type', async () => {
      const event = new CustomEvent('action', {
        detail: { extensionId: 'ext-1', eventType: 'UNKNOWN_TYPE' },
      });
      await component.performAction(event);
      expect(component.busy).toBe(false);
    });
  });

  describe('global event lock', () => {
    beforeEach(() => fixture.detectChanges());

    it('should set busy=true when globalEventRunning$ emits true', async () => {
      const store = TestBed.inject(ExtensionStoreService);
      store.setExtensions([{ id: 'e1', code: 'e1', name: 'E1', repoCode: 'test-repo', lastEventStatus: 'RUNNING' }], 'test-repo');
      await fixture.whenStable();
      expect(component.busy).toBe(true);
    });

    it('should set busy=false when globalEventRunning$ emits false', async () => {
      const store = TestBed.inject(ExtensionStoreService);
      store.setExtensions([{ id: 'e1', code: 'e1', name: 'E1', repoCode: 'test-repo', lastEventStatus: 'RUNNING' }], 'test-repo');
      await fixture.whenStable();
      store.setExtensions([{ id: 'e1', code: 'e1', name: 'E1', repoCode: 'test-repo', lastEventStatus: 'SUCCESS' }], 'test-repo');
      await fixture.whenStable();
      expect(component.busy).toBe(false);
    });
  });

  describe('actions for all extensions', () => {
    const buttons = () => [...fixture.nativeElement.querySelectorAll('.repo-ext-operation')] as any[];

    afterEach(() => vi.useRealTimers());

    it('are not shown if the repository does not allow them', () => {
      fixture.detectChanges();
      expect(buttons()).toHaveLength(0);
    });

    const show = async (...extensions: Partial<Extension>[]) => {
      mockExtService.getExtensionsForRepository.mockResolvedValue(
        extensions.map((extension, i) => createMockExtension({ id: `e${i}`, code: `e${i}`, repoCode: 'test-repo', ...extension }))
      );
      component.repoBulkOperations = true;
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();
    };
    const available = () => buttons().filter((button) => !button.disabled).map((button) => button.textContent.trim());
    const missing = { installed: false, installationNeeded: true };
    const current = { installed: true, installationNeeded: false };
    const outdated = { installed: true, installationNeeded: true };

    it('are not shown before the first update of the repository', async () => {
      await show();
      expect(buttons()).toHaveLength(0);

      store.setExtensions([createMockExtension({ repoCode: 'test-repo', ...missing })], 'test-repo');
      fixture.detectChanges();
      expect(buttons()).toHaveLength(3);
    });

    it('do not depend on the extensions of another repository', async () => {
      store.setExtensions([createMockExtension({ repoCode: 'other', ...outdated })], 'other');
      await show();
      expect(buttons()).toHaveLength(0);
    });

    it('only offer the installation if nothing is installed', async () => {
      await show(missing, missing);
      expect(available()).toEqual(['Install all']);
    });

    it('do not offer the installation if everything is installed and current', async () => {
      await show(current, current);
      expect(available()).toEqual(['Reload all', 'Uninstall all']);
    });

    it.each([['a new version', outdated], ['an extension that is not installed', missing]])('offer everything if there is %s', async (_, extension) => {
      await show(current, extension);
      expect(available()).toEqual(['Install all', 'Reload all', 'Uninstall all']);
    });

    it('stay the same when the list is filtered', async () => {
      await show(current);
      component.filterValueChanged({ target: { value: 'no such extension' } } as unknown as Event);
      fixture.detectChanges();
      expect(available()).toEqual(['Reload all', 'Uninstall all']);
    });

    it('are shown if the repository allows them', async () => {
      await show(outdated);
      expect(buttons().map((button) => button.textContent.trim())).toEqual(['Install all', 'Reload all', 'Uninstall all']);
    });

    it('follow the event and the extensions until the event has ended', async () => {
      await show(outdated);
      vi.useFakeTimers();
      mockEventService.getEvent.mockResolvedValueOnce({ eventId: 'evt-all', type: 'INSTALL_REPOSITORY', status: 'RUNNING', progressPercentage: 50 });

      await component.processRepository({ eventType: InstallerEventType.INSTALL_REPOSITORY, excludedExtensions: ['foreign'] });

      expect(mockInstallerService.processRepository).toHaveBeenCalledWith('INSTALL_REPOSITORY', 'test-repo', expect.any(String), expect.any(Headers), ['foreign']);
      expect(component.operationRunning).toBe(true);
      expect(buttons()).toHaveLength(3);
      expect(buttons().every((button) => button.disabled)).toBe(true);
      const reads = mockExtService.getExtensionsForRepository.mock.calls.length;

      await vi.advanceTimersByTimeAsync(3_000);

      expect(component.operationRunning).toBe(false);
      expect(component.operationEvent.status).toBe('SUCCESS');
      expect(mockExtService.getExtensionsForRepository.mock.calls.length).toBe(reads + 1);
      await vi.advanceTimersByTimeAsync(10_000);
      expect(mockEventService.getEvent).toHaveBeenCalledTimes(2);
    });

    it('go on when the state can not be read once', async () => {
      fixture.detectChanges();
      await fixture.whenStable();
      vi.useFakeTimers();
      mockEventService.getEvent.mockRejectedValueOnce(new Error('busy'));
      await component.processRepository({ eventType: InstallerEventType.RELOAD_REPOSITORY, excludedExtensions: [] });
      expect(component.operationRunning).toBe(true);
      await vi.advanceTimersByTimeAsync(3_000);
      expect(component.operationRunning).toBe(false);
    });

    it('can be used again if the server refuses the action', async () => {
      mockInstallerService.processRepository.mockRejectedValue(new Error('refused'));
      fixture.detectChanges();
      await component.processRepository({ eventType: InstallerEventType.UNINSTALL_REPOSITORY, excludedExtensions: [] });
      expect(component.operationRunning).toBe(false);
      expect(mockEventService.getEvent).not.toHaveBeenCalled();
    });

    it('are followed again after the page is loaded again', async () => {
      component.repoRunningEventId = 'evt-old';
      fixture.detectChanges();
      await fixture.whenStable();
      expect(mockEventService.getEvent).toHaveBeenCalledWith('evt-old', expect.any(String), expect.any(Headers));
    });
  });

  describe('handleRefreshExtension', () => {
    beforeEach(() => fixture.detectChanges());

    it('should handle EXTENSION_REFRESH document event without throwing', () => {
      const event = new CustomEvent('easy-refresh-extension', {
        detail: { config: { key: 'value' } },
        bubbles: true,
      });
      expect(() => document.dispatchEvent(event)).not.toThrow();
    });
  });

  describe('properties', () => {
    beforeEach(() => fixture.detectChanges());

    it('defaults repoValidated to true', () => {
      expect(component.repoValidated).toBe(true);
    });

    it('defaults repoUpdateBusy to false', () => {
      expect(component.repoUpdateBusy).toBe(false);
    });

    it('emits update event when update output fires', () => {
      const spy = vi.fn();
      component.update.subscribe(spy);
      component.update.emit();
      expect(spy).toHaveBeenCalled();
    });
  });

  describe('states', () => {
    const page = () => fixture.nativeElement as HTMLElement;
    const show = async () => {
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();
    };

    beforeEach(() => {
      vi.spyOn(console, 'error').mockImplementation(() => {});
      component.repoName = 'My repository';
    });

    afterEach(() => vi.restoreAllMocks());

    it('reads the extensions again when a dialog has started an action in this repository only', async () => {
      await show();
      mockExtService.getExtensionsForRepository.mockClear();
      document.dispatchEvent(new CustomEvent(AppEvent.EXTENSION_REFRESH, { detail: { extensionId: 'ext-1', repoCode: 'other' } }));
      expect(mockExtService.getExtensionsForRepository).not.toHaveBeenCalled();
      document.dispatchEvent(new CustomEvent(AppEvent.EXTENSION_REFRESH, { detail: { extensionId: 'ext-1', repoCode: 'test-repo' } }));
      expect(mockExtService.getExtensionsForRepository).toHaveBeenCalledTimes(1);
      await fixture.whenStable();
    });

    it('says that it loads', () => {
      mockExtService.getExtensionsForRepository.mockReturnValue(new Promise(() => {}));
      fixture.detectChanges();
      fixture.detectChanges();
      expect(page().querySelector('.repo-ext-container')?.getAttribute('aria-busy')).toBe('true');
      expect(page().querySelector('.easy-state ui5-busy-indicator')).not.toBeNull();
      expect(page().textContent).not.toContain('has not been fetched yet');
    });

    it('offers to fetch a repository that was never updated', async () => {
      const update = vi.fn();
      component.update.subscribe(update);
      await show();
      expect(page().textContent).toContain('My repository has not been fetched yet');
      (page().querySelector('.easy-state-fetch') as HTMLElement).click();
      expect(update).toHaveBeenCalledTimes(1);
    });

    it('says that an updated repository has no extensions', async () => {
      component.repoLastUpdateStatus = 'SUCCESS';
      await show();
      expect(page().textContent).toContain('My repository has no extensions');
    });

    it('tells an error instead of an empty list', async () => {
      mockExtService.getExtensionsForRepository.mockRejectedValue(Object.assign(new Error('x'), { status: 500 }));
      await show();
      expect(page().querySelector('[role=alert]')?.textContent).toContain('The extensions could not be loaded');
      expect(page().textContent).not.toContain('has not been fetched yet');
    });

    it('says that the last update has failed, and opens its event', async () => {
      const opened: any[] = [];
      const listener = (event: Event) => opened.push((event as CustomEvent).detail);
      document.addEventListener(AppEvent.EVENT_DETAILS_OPEN, listener);
      component.repoLastUpdateStatus = 'FAILED';
      component.repoLastUpdateEventId = 'evt-9';
      mockExtService.getExtensionsForRepository.mockResolvedValue(createMockExtensions(1, { repoCode: 'test-repo' }));
      await show();
      const banner = page().querySelector('.repo-ext-update-failed') as HTMLElement;
      expect(banner.textContent).toContain('The last update of My repository failed');
      (banner.querySelector('ui5-button') as HTMLElement).click();
      document.removeEventListener(AppEvent.EVENT_DETAILS_OPEN, listener);
      expect(opened).toEqual([{ eventId: 'evt-9' }]);
    });

    it('says that nothing matches the search, and clears it', async () => {
      mockExtService.getExtensionsForRepository.mockResolvedValue(createMockExtensions(2, { repoCode: 'test-repo' }));
      await show();
      component.setFilter('Nothing-Like-This');
      await vi.waitFor(() => {
        fixture.detectChanges();
        expect(page().textContent).toContain('No extension matches "Nothing-Like-This"');
      });
      (page().querySelector('.easy-state-clear') as HTMLElement).click();
      await vi.waitFor(() => {
        fixture.detectChanges();
        expect(page().querySelector('.easy-state')).toBeNull();
      });
    });

    it('offers no change to a user who may only look', async () => {
      component.repoReadOnly = true;
      component.repoBulkOperations = true;
      mockExtService.getExtensionsForRepository.mockResolvedValue(createMockExtensions(1, { repoCode: 'test-repo' }));
      await show();
      const buttons = [...page().querySelectorAll('ui5-button')].map((button) => button.textContent?.trim());
      expect(buttons).not.toContain('Update');
      expect(buttons.filter((text) => /all/i.test(text ?? ''))).toEqual([]);
    });
  });
});
