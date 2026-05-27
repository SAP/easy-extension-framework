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
import { RepoTabsComponent } from './repo-tabs.component';
import { RepositoryService, EasyInstallerService } from '../../services';
import { ExtensionStoreService } from '../../stores';

describe('RepoTabsComponent', () => {
  let component: RepoTabsComponent;
  let fixture: ComponentFixture<RepoTabsComponent>;
  let mockRepoService: { getRepositories: jest.Mock };
  let mockInstallerService: { updateRepository: jest.Mock };
  let mockExtensionStore: { setExtensions: jest.Mock };

  beforeEach(async () => {
    mockRepoService = { getRepositories: jest.fn().mockResolvedValue([]) };
    mockInstallerService = { updateRepository: jest.fn().mockResolvedValue({ success: true }) };
    mockExtensionStore = { setExtensions: jest.fn() };

    await TestBed.configureTestingModule({
      imports: [RepoTabsComponent],
      providers: [
        { provide: RepositoryService, useValue: mockRepoService },
        { provide: EasyInstallerService, useValue: mockInstallerService },
        { provide: ExtensionStoreService, useValue: mockExtensionStore },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(RepoTabsComponent);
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

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('No repository configured');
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

  it('should sync extensions from repository payload into store', async () => {
    mockRepoService.getRepositories.mockResolvedValue([
      {
        code: 'r1',
        name: 'Repo 1',
        validated: true,
        extensions: [{ id: 'e1' }, { id: 'e2' }],
      },
      {
        code: 'r2',
        name: 'Repo 2',
        validated: true,
        extensions: [],
      },
    ]);

    await component.getRepositories();

    expect(mockExtensionStore.setExtensions).toHaveBeenCalledWith([{ id: 'e1' }, { id: 'e2' }], 'r1');
    expect(mockExtensionStore.setExtensions).toHaveBeenCalledWith([], 'r2');
  });

  it('should set busy=false after repository update completes', async () => {
    component.repoList = [{ code: 'r1', name: 'R1', validated: true }];
    fixture.detectChanges();

    const fakeCurrentTarget = { getAttribute: jest.fn().mockReturnValue('r1') } as any;
    const event = { currentTarget: fakeCurrentTarget } as Event;

    await component.buttonClick(event);

    expect(component.busy).toBe(false);
    expect(mockInstallerService.updateRepository).toHaveBeenCalled();
  });

  it('should call updateRepository with the repo code from the event target', async () => {
    component.repoList = [{ code: 'r1', name: 'R1', validated: true }];
    const fakeCurrentTarget = { getAttribute: jest.fn().mockReturnValue('my-repo') } as any;
    const event = { currentTarget: fakeCurrentTarget } as Event;

    await component.buttonClick(event);

    expect(mockInstallerService.updateRepository).toHaveBeenCalledWith(
      'my-repo',
      expect.any(String),
      expect.any(Headers)
    );
  });

  it('onKeydown should trigger buttonClick on Enter', async () => {
    const clickSpy = jest.spyOn(component, 'buttonClick').mockResolvedValue();
    const event = new KeyboardEvent('keydown', { key: 'Enter' });
    component.onKeydown(event);
    expect(clickSpy).toHaveBeenCalledWith(event);
  });
});
