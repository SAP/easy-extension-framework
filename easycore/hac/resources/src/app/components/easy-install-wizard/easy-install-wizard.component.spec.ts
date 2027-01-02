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
import { EasyExtensionService, EasyInstallerService } from '../../services';
import { EasyInstallWizardComponent } from './easy-install-wizard.component';

describe('EasyInstallWizardComponent', () => {
  let component: EasyInstallWizardComponent;
  let fixture: ComponentFixture<EasyInstallWizardComponent>;
  let installer: { installExtension: vi.Mock };
  let extensions: { getExtensionsForRepository: vi.Mock };

  beforeEach(async () => {
    installer = { installExtension: vi.fn().mockResolvedValue({ success: true, eventId: 'evt-1' }) };
    extensions = { getExtensionsForRepository: vi.fn() };
    await TestBed.configureTestingModule({
      imports: [EasyInstallWizardComponent],
      providers: [
        { provide: EasyInstallerService, useValue: installer },
        { provide: EasyExtensionService, useValue: extensions },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(EasyInstallWizardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.clearAllTimers();
    TestBed.resetTestingModule();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should start with the dialog closed', () => {
    expect(component.isOpen).toBe(false);
  });

  it('should start at step 0', () => {
    expect(component.currentStep).toBe(0);
  });

  it('should have 2 total steps', () => {
    expect(component.totalSteps).toBe(2);
  });

  describe('next()', () => {
    it('should advance to the next step', () => {
      component.next();
      expect(component.currentStep).toBe(1);
    });

    it('should not go beyond totalSteps - 1', () => {
      component.currentStep = component.totalSteps - 1;
      component.next();
      expect(component.currentStep).toBe(component.totalSteps - 1);
    });
  });

  describe('back()', () => {
    it('should go to the previous step', () => {
      component.currentStep = 1;
      component.back();
      expect(component.currentStep).toBe(0);
    });

    it('should not go below 0', () => {
      component.currentStep = 0;
      component.back();
      expect(component.currentStep).toBe(0);
    });
  });

  describe('close()', () => {
    it('should close the dialog', () => {
      component.isOpen = true;
      component.close();
      expect(component.isOpen).toBe(false);
    });
  });

  describe('handleOpen()', () => {
    const extension = { id: 'ext-1', name: 'My Extension', configurationSchema: {} };

    it('should open the dialog and set the extension', () => {
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [extension] },
      });
      component.handleOpen(event);

      expect(component.isOpen).toBe(true);
      expect(component.extension).toEqual(extension);
    });

    it('should reset to step 0 when opened', () => {
      component.currentStep = 1;
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [extension] },
      });
      component.handleOpen(event);

      expect(component.currentStep).toBe(0);
    });

    it('should set the eventType from the event detail', () => {
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [extension], eventType: 'INSTALL_EXTENSION' },
      });
      component.handleOpen(event);
      expect(component.eventType).toBe('INSTALL_EXTENSION');
    });

    it('should log error and not open when extension is not found', () => {
      const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'missing', extensions: [] },
      });
      component.handleOpen(event);

      expect(component.isOpen).toBe(false);
      expect(errorSpy).toHaveBeenCalled();
      errorSpy.mockRestore();
    });
  });

  describe('initEditor() via setTimeout', () => {
    it('does nothing when editor_holder element is absent', () => {
      vi.useFakeTimers();
      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [{ id: 'ext-1', name: 'Ext', configurationSchema: {} }] },
      });
      component.handleOpen(event);
      expect(() => vi.runAllTimers()).not.toThrow();
      vi.useRealTimers();
    });

    it('does not throw when editor_holder is present', () => {
      vi.useFakeTimers();
      const holder = document.createElement('div');
      holder.id = 'editor_holder';
      document.body.appendChild(holder);

      const event = new CustomEvent('easy-installwizard-open', {
        detail: { extensionId: 'ext-1', extensions: [{ id: 'ext-1', name: 'Ext', configurationSchema: { type: 'object' } }] },
      });
      component.handleOpen(event);
      // JSONEditor is not available in jsdom — just verify it doesn't crash the component
      expect(() => vi.runAllTimers()).not.toThrow();

      holder.remove();
      vi.useRealTimers();
    });
  });

  describe('install()', () => {
    const schema = {
      type: 'object',
      required: ['endpoint'],
      properties: {
        endpoint: { type: 'string', title: 'Endpoint' },
        size: { type: 'integer', title: 'Size', default: 5 },
        apiKey: { type: 'string', title: 'Key', format: 'password' },
      },
    };
    let refreshed: any[];
    const refreshListener = (e: Event) => refreshed.push((e as CustomEvent).detail);

    const open = async (extension: Record<string, unknown> = {}) => {
      component.handleOpen(new CustomEvent('easy-installwizard-open', {
        detail: {
          extensionId: 'ext-1',
          repoCode: 'repo-1',
          extensions: [{ id: 'ext-1', name: 'Ext', configurationSchema: schema, ...extension }],
        },
      }));
      component.next();
      fixture.detectChanges();
      await vi.waitFor(() => expect(document.querySelector('#editor_holder [data-schemapath]')).toBeTruthy());
      await new Promise((resolve) => setTimeout(resolve, 50));
    };
    const input = (name: string) => document.querySelector<HTMLInputElement>(`#editor_holder [name="root[${name}]"]`)!;
    const enter = (name: string, value: string) => {
      input(name).value = value;
      input(name).dispatchEvent(new Event('change', { bubbles: true }));
    };
    const alerts = () => [...fixture.nativeElement.querySelectorAll('[role=alert]')].map((e: any) => e.textContent.replace(/\s+/g, ' ').trim());

    beforeEach(() => {
      vi.spyOn(console, 'error').mockImplementation(() => {});
      document.body.appendChild(fixture.nativeElement);
      refreshed = [];
      document.addEventListener('easy-refresh-extension', refreshListener);
    });

    afterEach(() => {
      document.removeEventListener('easy-refresh-extension', refreshListener);
      fixture.nativeElement.remove();
      vi.restoreAllMocks();
    });

    it('sends the values as JSON text, closes and tells the repository', async () => {
      await open();
      enter('endpoint', 'https://api.example.com');
      await component.install();

      expect(installer.installExtension).toHaveBeenCalledTimes(1);
      const [repository, id, configuration] = installer.installExtension.mock.calls[0];
      expect([repository, id]).toEqual(['repo-1', 'ext-1']);
      expect(JSON.parse(configuration)).toEqual(expect.objectContaining({ endpoint: 'https://api.example.com', size: 5 }));
      expect(component.isOpen).toBe(false);
      expect(refreshed).toEqual([{ extensionId: 'ext-1', repoCode: 'repo-1' }]);
    });

    it('starts with the stored values that the schema still has', async () => {
      await open({ installConfiguration: { endpoint: 'https://stored.example.com', size: 7, removed: 'x' } });
      await component.install();
      const configuration = JSON.parse(installer.installExtension.mock.calls[0][2]);
      expect(configuration).toEqual(expect.objectContaining({ endpoint: 'https://stored.example.com', size: 7 }));
      expect(configuration).not.toHaveProperty('removed');
    });

    it('keeps a stored secret that was not entered again, without an empty value for it', async () => {
      await open({ installConfiguration: { endpoint: 'https://a.example.com' }, hiddenSettings: ['apiKey'] });
      expect(input('apiKey').placeholder).toContain('Stored');
      await component.install();
      const call = installer.installExtension.mock.calls[0];
      expect(JSON.parse(call[2])).not.toHaveProperty('apiKey');
      expect(call[5]).toEqual(['apiKey']);
    });

    it('sends a secret that was entered again', async () => {
      await open({ installConfiguration: { endpoint: 'https://a.example.com' }, hiddenSettings: ['apiKey'] });
      enter('apiKey', 'new-value');
      await component.install();
      const call = installer.installExtension.mock.calls[0];
      expect(JSON.parse(call[2]).apiKey).toBe('new-value');
      expect(call[5]).toEqual([]);
    });

    it('keeps a list of secrets that stays empty', async () => {
      const keys = { type: 'array', items: { type: 'string', format: 'password' } };
      await open({ configurationSchema: { type: 'object', properties: { keys } }, installConfiguration: { keys: [] }, hiddenSettings: ['keys'] });
      await component.install().catch(() => {});
      const call = installer.installExtension.mock.calls[0];
      expect(JSON.parse(call[2])).not.toHaveProperty('keys');
      expect(call[5]).toEqual(['keys']);
      expect(component.lostSecrets).toBe('');
    });

    it('says that a secret in the rows of a list must be entered again', async () => {
      const shops = { type: 'array', items: { type: 'object', properties: { name: { type: 'string' }, pin: { type: 'string', format: 'password' } } } };
      await open({ configurationSchema: { type: 'object', properties: { shops } }, installConfiguration: { shops: [{ name: 'a' }] }, hiddenSettings: ['shops.pin'] });
      expect(fixture.nativeElement.querySelector('.easy-wizard-lost').textContent).toContain('shops.pin');
      await component.install();
      expect(installer.installExtension.mock.calls[0][5]).toEqual([]);
    });

    it('sends nothing while a required value is missing, and says which', async () => {
      await open();
      await component.install();
      expect(installer.installExtension).not.toHaveBeenCalled();
      expect(alerts()).toEqual(['Enter a value for Endpoint.']);
      expect(input('endpoint').getAttribute('aria-invalid')).toBe('true');
      expect(document.getElementById(input('endpoint').getAttribute('aria-describedby')!)?.textContent).toContain('Endpoint');
      expect(document.activeElement).toBe(input('endpoint'));
    });

    it('stays open with each reason when the server refuses it', async () => {
      installer.installExtension.mockRejectedValue(Object.assign(new Error('a b'), { status: 400, response: { message: 'a b', problems: ['Reason a.', 'Reason b.'] } }));
      await open();
      enter('endpoint', 'https://api.example.com');
      await component.install();
      expect(component.isOpen).toBe(true);
      expect(alerts()).toEqual([expect.stringMatching(/^The extension could not be installed: ?Reason a\. ?Reason b\.$/)]);
      expect(input('endpoint').value).toBe('https://api.example.com');
      expect(refreshed).toEqual([]);
    });

    it('sends one request for two clicks', async () => {
      await open();
      enter('endpoint', 'https://api.example.com');
      await Promise.all([component.install(), component.install()]);
      expect(installer.installExtension).toHaveBeenCalledTimes(1);
    });

    it.each([['RUNNING', false], ['SUCCESS', true]])('asks for the state when the answer is lost: %s', async (lastEventStatus, staysOpen) => {
      installer.installExtension.mockRejectedValue(new TypeError('Failed to fetch'));
      extensions.getExtensionsForRepository.mockResolvedValue([{ id: 'ext-1', lastEventStatus }]);
      await open();
      enter('endpoint', 'https://api.example.com');
      await component.install();
      expect(installer.installExtension).toHaveBeenCalledTimes(1);
      expect(component.isOpen).toBe(staysOpen);
      expect(alerts().length).toBe(staysOpen ? 1 : 0);
    });
  });
});
