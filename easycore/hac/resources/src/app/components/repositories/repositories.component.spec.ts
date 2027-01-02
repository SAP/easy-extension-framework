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
import { BehaviorSubject } from 'rxjs';
import { RepositoriesComponent } from './repositories.component';
import { RepositoryService, EasyInstallerService } from '../../services';
import { ExtensionStoreService } from '../../stores';

describe('RepositoriesComponent', () => {
  let component: RepositoriesComponent;
  let fixture: ComponentFixture<RepositoriesComponent>;
  let mockRepoService: { getRepositories: vi.Mock };
  let mockInstallerService: { updateRepository: vi.Mock };
  let mockExtensionStore: { setExtensions: vi.Mock };

  beforeEach(async () => {
    mockRepoService = { getRepositories: vi.fn().mockResolvedValue([]) };
    mockInstallerService = { updateRepository: vi.fn().mockResolvedValue({ success: true }) };
    mockExtensionStore = {
      setExtensions: vi.fn(),
      extensions$: new BehaviorSubject([]),
      globalEventRunning$: new BehaviorSubject(false),
      get extensions() { return []; },
    };

    await TestBed.configureTestingModule({
      imports: [RepositoriesComponent],
      providers: [
        { provide: RepositoryService, useValue: mockRepoService },
        { provide: EasyInstallerService, useValue: mockInstallerService },
        { provide: ExtensionStoreService, useValue: mockExtensionStore },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(RepositoriesComponent);
    component = fixture.componentInstance;
  });

  afterEach(() => TestBed.resetTestingModule());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should call getRepositories on init', async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    expect(mockRepoService.getRepositories).toHaveBeenCalled();
  });

  it('should show the "no repository" panel when the list is empty', async () => {
    mockRepoService.getRepositories.mockResolvedValue([]);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Connect your first repository');
  });

  it('should populate repoList from the service response', async () => {
    mockRepoService.getRepositories.mockResolvedValue([
      { code: 'r1', name: 'Repo 1', validated: true },
      { code: 'r2', name: 'Repo 2', validated: false },
    ]);
    fixture.detectChanges();
    await fixture.whenStable();

    expect(component.repoList).toHaveLength(2);
    expect(component.repoList[0].code).toBe('r1');
  });

  it('should handle getRepositories error gracefully', async () => {
    mockRepoService.getRepositories.mockRejectedValue(new Error('Network error'));
    await component.getRepositories();
    expect(component.repoList).toHaveLength(0);
  });

  it('should handle updateRepository error gracefully', async () => {
    mockInstallerService.updateRepository.mockRejectedValue(new Error('Update failed'));
    const repo = { code: 'r1', name: 'Repo 1', validated: true };
    await component.updateRepository(repo as any);
    expect(component.busy).toBe(false);
  });

  it('should sync extensions from repository payload into store', async () => {
    mockRepoService.getRepositories.mockResolvedValue([
      { code: 'r1', name: 'Repo 1', validated: true, extensions: [{ id: 'e1' }, { id: 'e2' }] },
      { code: 'r2', name: 'Repo 2', validated: true, extensions: [] },
    ]);

    await component.getRepositories();

    expect(mockExtensionStore.setExtensions).toHaveBeenCalledWith([{ id: 'e1' }, { id: 'e2' }], 'r1');
    expect(mockExtensionStore.setExtensions).toHaveBeenCalledWith([], 'r2');
  });

  describe('updateRepository', () => {
    const repo = { code: 'r1', name: 'Repo 1', validated: true };

    it('should call updateRepository service with the repo code', async () => {
      await component.updateRepository(repo);
      expect(mockInstallerService.updateRepository).toHaveBeenCalledWith(
        'r1', expect.any(String), expect.any(Headers)
      );
    });

    it('should set busy=false after update completes', async () => {
      await component.updateRepository(repo);
      expect(component.busy).toBe(false);
    });
  });

  describe('states', () => {
    const show = async () => {
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();
      return fixture.nativeElement as HTMLElement;
    };

    it('does not say that there is no repository before the server has answered', () => {
      mockRepoService.getRepositories.mockReturnValue(new Promise(() => {}));
      fixture.detectChanges();
      expect(fixture.nativeElement.textContent).not.toContain('Connect your first repository');
      expect(fixture.nativeElement.querySelector('.easy-state ui5-busy-indicator')).not.toBeNull();
    });

    it('says that the list could not be loaded, and loads it again on request', async () => {
      mockRepoService.getRepositories.mockRejectedValueOnce(Object.assign(new Error('x'), { status: 500 }));
      const page = await show();
      expect(page.querySelector('[role=alert]')?.textContent).toContain('The extensions could not be loaded');
      expect(page.textContent).not.toContain('Connect your first repository');

      (page.querySelector('.easy-state-retry') as HTMLElement).click();
      await fixture.whenStable();
      fixture.detectChanges();
      expect(page.textContent).toContain('Connect your first repository');
    });

    it('keeps the list when it can not be refreshed, and says so', async () => {
      mockRepoService.getRepositories.mockResolvedValueOnce([{ code: 'r1', name: 'Repo 1', validated: true }]);
      const page = await show();
      mockRepoService.getRepositories.mockRejectedValueOnce(new TypeError('Failed to fetch'));
      await component.getRepositories();
      expect(component.repoList).toHaveLength(1);
      expect(page.querySelector('.easy-outdated')?.textContent).toContain('It could not be refreshed. The server could not be reached.');
    });

    it('tells a user who may only look', async () => {
      mockRepoService.getRepositories.mockResolvedValue([{ code: 'r1', name: 'Repo 1', validated: true, readOnly: true }]);
      const page = await show();
      expect(page.querySelector('.easy-read-only')?.textContent).toContain('You can look, but not change anything');
    });

    it('reads the repositories again after a failed update, because they say that it has failed', async () => {
      mockInstallerService.updateRepository.mockRejectedValue(new Error('Update failed'));
      await component.updateRepository({ code: 'r1', name: 'Repo 1', validated: true } as any);
      expect(mockRepoService.getRepositories).toHaveBeenCalledTimes(1);
    });
  });
});
