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
import { RepositoryOperationDialogComponent } from './repository-operation-dialog.component';
import { RepositoryService, InstallerEventType } from '../../services';

describe('RepositoryOperationDialogComponent', () => {
  let component: RepositoryOperationDialogComponent;
  let fixture: ComponentFixture<RepositoryOperationDialogComponent>;
  let mockRepositoryService: { getOperationPlan: vi.Mock };

  beforeEach(async () => {
    mockRepositoryService = { getOperationPlan: vi.fn() };
    await TestBed.configureTestingModule({
      imports: [RepositoryOperationDialogComponent],
      providers: [{ provide: RepositoryService, useValue: mockRepositoryService }],
    }).compileComponents();
    fixture = TestBed.createComponent(RepositoryOperationDialogComponent);
    component = fixture.componentInstance;
    component.repoCode = 'test-repo';
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  const text = () => fixture.nativeElement.textContent as string;
  const confirmButton = () => fixture.nativeElement.querySelector('.repo-operation-confirm') as HTMLElement | null;

  it('shows the extensions in the order of the plan and emits the action when it is confirmed', async () => {
    mockRepositoryService.getOperationPlan.mockResolvedValue({
      extensions: [{ id: 'base', name: 'Base', availableVersion: '1.0' }, { id: 'top', installedVersion: '1.0', availableVersion: '2.0' }],
      problems: [],
    });
    const confirmed = vi.fn();
    component.confirmed.subscribe(confirmed);

    await component.open(InstallerEventType.INSTALL_REPOSITORY);

    expect(mockRepositoryService.getOperationPlan).toHaveBeenCalledWith('test-repo', 'INSTALL_REPOSITORY', expect.any(String), expect.any(Headers));
    const items = [...fixture.nativeElement.querySelectorAll('.repo-operation-extensions li')].map((li: any) => li.textContent.replace(/\s+/g, ' ').trim());
    expect(items).toEqual(['Base 1.0', 'top 1.0 \u2192 2.0']);
    expect(confirmed).not.toHaveBeenCalled();

    confirmButton()!.click();

    expect(confirmed).toHaveBeenCalledWith('INSTALL_REPOSITORY');
    expect(component.isOpen).toBe(false);
  });

  it('shows the problems and can not be confirmed', async () => {
    mockRepositoryService.getOperationPlan.mockResolvedValue({ extensions: [{ id: 'top' }], problems: ["Extension 'top' requires 'base'"] });
    const confirmed = vi.fn();
    component.confirmed.subscribe(confirmed);

    await component.open(InstallerEventType.INSTALL_REPOSITORY);
    component.confirm();

    expect(text()).toContain("Extension 'top' requires 'base'");
    expect(confirmButton()).toBeNull();
    expect(confirmed).not.toHaveBeenCalled();
  });

  it('says when there is nothing to do', async () => {
    mockRepositoryService.getOperationPlan.mockResolvedValue({ extensions: [], problems: [] });
    await component.open(InstallerEventType.UNINSTALL_REPOSITORY);
    expect(text()).toContain('No extension of this repository is installed.');
    expect(confirmButton()).toBeNull();
  });

  it('can not be confirmed when the plan can not be read', async () => {
    mockRepositoryService.getOperationPlan.mockRejectedValue(new Error('down'));
    await component.open(InstallerEventType.RELOAD_REPOSITORY);
    expect(text()).toContain('Failed to find out what would be done.');
    expect(confirmButton()).toBeNull();
  });
});
