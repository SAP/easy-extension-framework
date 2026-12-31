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
  const rows = () => [...fixture.nativeElement.querySelectorAll('.repo-operation-extensions li')].map((li: any) => li.textContent.replace(/\s+/g, ' ').trim());
  const problems = () =>
    [...fixture.nativeElement.querySelectorAll('.repo-operation-extensions li')].map((li: any) => [...li.querySelectorAll('.repo-operation-extension-problem')].map((e: any) => e.textContent));
  const checkboxes = () => [...fixture.nativeElement.querySelectorAll('ui5-checkbox')] as (HTMLElement & { text: string; checked: boolean })[];
  const check = (index: number, checked: boolean) => {
    checkboxes()[index].checked = checked;
    checkboxes()[index].dispatchEvent(new Event('change'));
  };
  const confirmButton = () => fixture.nativeElement.querySelector('.repo-operation-confirm') as HTMLElement | null;

  it('shows the extensions in the order of the plan and emits the action when it is confirmed', async () => {
    mockRepositoryService.getOperationPlan.mockResolvedValue({
      extensions: [{ id: 'base', name: 'Base', availableVersion: '1.0' }, { id: 'top', installedVersion: '1.0', availableVersion: '2.0' }],
      problems: [],
    });
    const confirmed = vi.fn();
    component.confirmed.subscribe(confirmed);

    await component.open(InstallerEventType.INSTALL_REPOSITORY);

    expect(mockRepositoryService.getOperationPlan).toHaveBeenCalledWith('test-repo', 'INSTALL_REPOSITORY', expect.any(String), expect.any(Headers), []);
    expect(rows()).toEqual(['1.0', '1.0 \u2192 2.0']);
    expect(checkboxes().map((box) => [box.text, box.checked])).toEqual([['Base', true], ['top', true]]);
    expect(confirmed).not.toHaveBeenCalled();

    confirmButton()!.click();

    expect(confirmed).toHaveBeenCalledWith({ eventType: 'INSTALL_REPOSITORY', excludedExtensions: [] });
    expect(component.isOpen).toBe(false);
  });

  it('leaves out an extension that is not selected, and plans again', async () => {
    const top = { id: 'top', name: 'Top' };
    const other = { id: 'other', name: 'Other' };
    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions: [other, top], problems: ["Extension 'top' requires 'foreign'"] });
    const confirmed = vi.fn();
    component.confirmed.subscribe(confirmed);
    await component.open(InstallerEventType.INSTALL_REPOSITORY);
    expect(confirmButton()).toBeNull();

    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions: [other], problems: [] });
    check(1, false);
    await fixture.whenStable();

    expect(mockRepositoryService.getOperationPlan).toHaveBeenLastCalledWith('test-repo', 'INSTALL_REPOSITORY', expect.any(String), expect.any(Headers), ['top']);
    // It stays in the list, so that it can be selected again
    expect(checkboxes().map((box) => [box.text, box.checked])).toEqual([['Other', true], ['Top', false]]);
    expect(text()).not.toContain('foreign');
    confirmButton()!.click();
    expect(confirmed).toHaveBeenCalledWith({ eventType: 'INSTALL_REPOSITORY', excludedExtensions: ['top'] });
  });

  it('shows a problem at the extension that has it', async () => {
    const missing = "Extension 'top' requires 'base'";
    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions: [{ id: 'base' }, { id: 'top', problems: [] }], problems: [] });
    await component.open(InstallerEventType.INSTALL_REPOSITORY);
    expect(problems()).toEqual([[], []]);

    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions: [{ id: 'top', problems: [missing] }], problems: [missing] });
    check(0, false);
    await fixture.whenStable();

    expect(problems()).toEqual([[], [missing]]);
    expect(checkboxes().map((box: any) => box.valueState)).toEqual(['None', 'Negative']);
    expect(text()).toContain('The marked extensions have problems.');
    // Not a second time above the list
    expect(text().split(missing).length).toBe(2);
    expect(confirmButton()).toBeNull();
  });

  it('can not be confirmed when no extension is selected', async () => {
    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions: [{ id: 'top' }], problems: [] });
    await component.open(InstallerEventType.INSTALL_REPOSITORY);
    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions: [], problems: [] });
    check(0, false);
    await fixture.whenStable();
    expect(confirmButton()).toBeNull();
    expect(text()).not.toContain('up to date');
  });

  it('uses the plan of the last selection when an older one comes later', async () => {
    const extensions = [{ id: 'base' }, { id: 'top' }];
    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions, problems: [] });
    await component.open(InstallerEventType.INSTALL_REPOSITORY);
    let answerOld!: (plan: unknown) => void;
    mockRepositoryService.getOperationPlan.mockReturnValueOnce(new Promise((resolve) => (answerOld = resolve)));
    const old = component.select('base', false);
    expect(component.canConfirm).toBe(false);
    mockRepositoryService.getOperationPlan.mockResolvedValueOnce({ extensions, problems: [] });
    await component.select('base', true);
    answerOld({ extensions: [], problems: ["Extension 'top' requires 'base'"] });
    await old;
    expect(component.canConfirm).toBe(true);
  });

  it('has no checkboxes for the other actions', async () => {
    mockRepositoryService.getOperationPlan.mockResolvedValue({ extensions: [{ id: 'top', name: 'Top', installedVersion: '1.0' }], problems: [] });
    await component.open(InstallerEventType.UNINSTALL_REPOSITORY);
    expect(checkboxes()).toEqual([]);
    expect(rows()).toEqual(['Top 1.0']);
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
