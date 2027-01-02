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
import { EasyExtensionService, EasyInstallerService, InstallerEventType } from '../../services';
import { ExtensionQuestionDialogComponent } from './extension-question-dialog.component';

describe('ExtensionQuestionDialogComponent', () => {
  let component: ExtensionQuestionDialogComponent;
  let fixture: ComponentFixture<ExtensionQuestionDialogComponent>;
  let extensions: { getOperationPlan: vi.Mock; getExtensionsForRepository: vi.Mock };
  let installer: { uninstallExtension: vi.Mock; reinstallExtension: vi.Mock };

  const extension = { id: 'loyalty', name: 'Loyalty', version: { installed: '1.2.0' }, revision: { installed: 'v2', available: 'v2' } } as any;
  const plan = { dependents: [], problems: [], nodes: 1, masterNodeGroup: null, uninstallScripts: [] };
  const dependent = { id: 'mails', name: 'Mails', installedVersion: '1.0.1' };

  beforeEach(() => {
    vi.spyOn(console, 'error').mockImplementation(() => {});
    extensions = { getOperationPlan: vi.fn().mockResolvedValue(plan), getExtensionsForRepository: vi.fn() };
    installer = { uninstallExtension: vi.fn().mockResolvedValue({ success: true }), reinstallExtension: vi.fn().mockResolvedValue({ success: true }) };
    TestBed.configureTestingModule({
      imports: [ExtensionQuestionDialogComponent],
      providers: [
        { provide: EasyExtensionService, useValue: extensions },
        { provide: EasyInstallerService, useValue: installer },
      ],
    });
    fixture = TestBed.createComponent(ExtensionQuestionDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  const ask = (eventType: string, more = {}) => component.open({ extension, repoCode: 'repo-1', eventType, ...more });
  const text = () => fixture.nativeElement.textContent.replace(/\s+/g, ' ');
  const confirmButton = () => fixture.nativeElement.querySelector('.ext-question-confirm') as HTMLElement | null;

  it('uninstalls only after the user has confirmed it', async () => {
    await ask(InstallerEventType.UNINSTALL_EXTENSION);
    expect(component.isOpen).toBe(true);
    expect(installer.uninstallExtension).not.toHaveBeenCalled();
    expect(text()).toContain('Loyalty 1.2.0 is removed from this server.');
    expect(text()).toContain('all data, because it has no uninstall scripts');
    expect(confirmButton()?.textContent?.trim()).toBe('Uninstall Loyalty');

    await component.confirm();
    expect(installer.uninstallExtension).toHaveBeenCalledWith('repo-1', 'loyalty', expect.anything(), expect.anything());
    expect(component.isOpen).toBe(false);
  });

  it('puts the focus on Cancel', () => {
    expect(fixture.nativeElement.querySelector('ui5-dialog').getAttribute('initial-focus')).toBe('ext-question-cancel');
  });

  it('names the nodes and the scripts', async () => {
    extensions.getOperationPlan.mockResolvedValue({ ...plan, nodes: 2, masterNodeGroup: 'backend', uninstallScripts: ['a.impex', 'b.impex'] });
    await ask(InstallerEventType.UNINSTALL_EXTENSION);
    expect(text()).toContain('removed from all 2 nodes, first from a node of the group "backend"');
    expect(text()).toContain('its 2 uninstall scripts delete');
    expect(text()).toContain('a.impex');
  });

  it('does not say that data is kept when the scripts are not known', async () => {
    extensions.getOperationPlan.mockResolvedValue({ ...plan, uninstallScripts: null });
    await ask(InstallerEventType.UNINSTALL_EXTENSION);
    expect(text()).toContain('if it has any');
    expect(text()).not.toContain('all data, because');
  });

  it('offers no uninstallation while another extension requires it', async () => {
    extensions.getOperationPlan.mockResolvedValue({ ...plan, dependents: [dependent], problems: ['blocked'] });
    await ask(InstallerEventType.UNINSTALL_EXTENSION);
    expect(text()).toContain("Loyalty can't be uninstalled yet");
    expect(text()).toContain('Mails 1.0.1');
    expect(confirmButton()).toBeNull();
    await component.confirm();
    expect(installer.uninstallExtension).not.toHaveBeenCalled();
  });

  it('stays open with the reasons when the server refuses it', async () => {
    installer.uninstallExtension.mockRejectedValue(Object.assign(new Error('x'), { status: 400, response: { problems: ['The system is locked.'] } }));
    await ask(InstallerEventType.UNINSTALL_EXTENSION);
    await component.confirm();
    expect(component.isOpen).toBe(true);
    expect(fixture.nativeElement.querySelector('[role=alert]').textContent).toContain('The system is locked.');
  });

  it('starts nothing when the plan can not be read, and reads it again on request', async () => {
    extensions.getOperationPlan.mockRejectedValueOnce(Object.assign(new Error('x'), { status: 500 }));
    await ask(InstallerEventType.UNINSTALL_EXTENSION);
    expect(confirmButton()).toBeNull();
    (fixture.nativeElement.querySelector('.ext-question-retry') as HTMLElement).click();
    await fixture.whenStable();
    expect(confirmButton()).not.toBeNull();
  });

  it('reloads without a question when no other extension is touched', async () => {
    await ask(InstallerEventType.RELOAD_EXTENSION);
    expect(installer.reinstallExtension).toHaveBeenCalledTimes(1);
    expect(component.isOpen).toBe(false);
  });

  it('opens with the reasons when a reload without a question is refused', async () => {
    installer.reinstallExtension.mockRejectedValue(Object.assign(new Error('x'), { status: 400, response: { message: 'Not now.' } }));
    await ask(InstallerEventType.RELOAD_EXTENSION);
    expect(component.isOpen).toBe(true);
    expect(text()).toContain('Not now.');
  });

  it('asks before it reloads other extensions too', async () => {
    extensions.getOperationPlan.mockResolvedValue({ ...plan, dependents: [dependent] });
    await ask(InstallerEventType.RELOAD_EXTENSION);
    expect(installer.reinstallExtension).not.toHaveBeenCalled();
    expect(text()).toContain('Mails 1.0.1');
    expect(confirmButton()?.textContent?.trim()).toBe('Reload 2 extensions');
    await component.confirm();
    expect(installer.reinstallExtension).toHaveBeenCalledTimes(1);
  });

  it('goes back to an older release only after the user has confirmed it', async () => {
    const confirmed = vi.fn();
    await ask(InstallerEventType.UPDATE_REPOSITORY, { release: 'v1', confirmed });
    expect(extensions.getOperationPlan).not.toHaveBeenCalled();
    expect(text()).toContain('Data is not converted back');
    expect(confirmed).not.toHaveBeenCalled();
    expect(confirmButton()?.textContent?.trim()).toBe('Go back to v1');
    await component.confirm();
    expect(confirmed).toHaveBeenCalledTimes(1);
  });
});
