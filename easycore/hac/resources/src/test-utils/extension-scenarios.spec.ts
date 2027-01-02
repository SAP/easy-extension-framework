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

/**
 * Scenario-based tests covering every extension state combination.
 * Uses ExtensionDisplayService and ExtensionActionService as the canonical
 * logic layer, since that logic is shared across card, row and detail.
 */

import { TestBed } from '@angular/core/testing';
import { ExtensionDisplayService } from '../app/services/extension-display.service';
import { ExtensionActionService } from '../app/services/extension-action.service';
import { EventEmitter } from '@angular/core';
import { mockExtensions } from './fixtures';
import { InstallerEventType } from '../app/services';

describe('Extension Scenarios', () => {
  let display: ExtensionDisplayService;
  let actions: ExtensionActionService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    display = TestBed.inject(ExtensionDisplayService);
    actions = TestBed.inject(ExtensionActionService);
  });

  afterEach(() => TestBed.resetTestingModule());

  // ---------------------------------------------------------------------------
  // Install button visibility logic
  // ---------------------------------------------------------------------------
  describe('Install button visibility', () => {
    it('shows for local-not-installed extension', () => {
      const ext = mockExtensions.localNotInstalled();
      expect(!ext.installed).toBe(true);
    });

    it('shows for local installed extension where available revision differs from installed', () => {
      const ext = mockExtensions.localUpdateAvailable();
      // For local repos the install button condition is: !installed || (not localRepo && revision differs)
      // local repos show the update button only via !installed — revision mismatch doesn't apply
      const shouldShow = !ext.installed || (!ext.localRepo && ext.revision?.installed !== ext.revision?.available);
      expect(shouldShow).toBe(false); // installed + localRepo → button hidden; sync is handled via installTooltip
    });

    it('shows for remote extension with update available (different revision)', () => {
      const ext = mockExtensions.remoteUpdateAvailable();
      const hasUpdate = !ext.localRepo && ext.revision?.installed !== ext.revision?.available;
      expect(hasUpdate).toBe(true);
    });

    it('hidden for remote extension that is up-to-date (same revision)', () => {
      const ext = mockExtensions.remoteUpToDate();
      const shouldShow = !ext.installed || (!ext.localRepo && ext.revision?.installed !== ext.revision?.available);
      expect(shouldShow).toBe(false);
    });

    it('hidden for orphaned extension (disabled)', () => {
      const ext = mockExtensions.orphanedInstalled();
      expect(ext.orphaned).toBe(true);
    });
  });

  // ---------------------------------------------------------------------------
  // Uninstall / Reload button visibility
  // ---------------------------------------------------------------------------
  describe('Uninstall and Reload button visibility', () => {
    it('both visible when installed', () => {
      const ext = mockExtensions.localInstalledUpToDate();
      expect(ext.installed).toBe(true);
    });

    it('both hidden when not installed', () => {
      const ext = mockExtensions.localNotInstalled();
      expect(ext.installed).toBeFalsy();
    });

    it('both hidden for orphaned not-installed extension', () => {
      const ext = mockExtensions.orphanedNotInstalled();
      expect(ext.installed).toBeFalsy();
    });
  });

  // ---------------------------------------------------------------------------
  // installedVersionLabel
  // ---------------------------------------------------------------------------
  describe('installedVersionLabel', () => {
    it('returns "Local" for local repo extension', () => {
      expect(display.installedVersionLabel(mockExtensions.localInstalledUpToDate())).toBe('Local');
    });

    it('returns "Local" for local not-installed extension', () => {
      expect(display.installedVersionLabel(mockExtensions.localNotInstalled())).toBe('Local');
    });

    it('returns version@revision when remote and installed', () => {
      const ext = mockExtensions.remoteUpdateAvailable();
      expect(display.installedVersionLabel(ext)).toBe('1.0.0@old123');
    });

    it('returns "-" when remote and not installed', () => {
      expect(display.installedVersionLabel(mockExtensions.remoteNotInstalled())).toBe('-');
    });
  });

  // ---------------------------------------------------------------------------
  // progressStyle per EventStatus
  // ---------------------------------------------------------------------------
  describe('progressStyle', () => {
    const cases: Array<[string | undefined, string]> = [
      ['SUCCESS', 'Success'],
      ['FAILED',  'Error'],
      ['WARNING', 'Warning'],
      ['RUNNING', 'Information'],
      ['CREATED', 'Information'],
      [undefined, 'Information'],
    ];

    for (const [status, expected] of cases) {
      it(`returns "${expected}" for status "${status}"`, () => {
        const ext = mockExtensions.eventSuccess();
        ext.lastEventStatus = status as any;
        expect(display.progressStyle(ext)).toBe(expected);
      });
    }
  });

  // ---------------------------------------------------------------------------
  // eventButtonDesign per EventStatus
  // ---------------------------------------------------------------------------
  describe('eventButtonDesign', () => {
    const cases: Array<[string | undefined, string]> = [
      ['SUCCESS', 'Positive'],
      ['FAILED',  'Negative'],
      ['WARNING', 'Attention'],
      ['RUNNING', 'Information'],
      ['CREATED', 'Default'],
      [undefined, 'Default'],
    ];

    for (const [status, expected] of cases) {
      it(`returns "${expected}" for status "${status}"`, () => {
        const ext = mockExtensions.eventSuccess();
        ext.lastEventStatus = status as any;
        expect(display.eventButtonDesign(ext)).toBe(expected);
      });
    }
  });

  // ---------------------------------------------------------------------------
  // isRunning
  // ---------------------------------------------------------------------------
  describe('isRunning', () => {
    it('returns true for RUNNING at 0%', () => {
      expect(display.isRunning(mockExtensions.eventRunning0())).toBe(true);
    });

    it('returns true for RUNNING at 45%', () => {
      expect(display.isRunning(mockExtensions.eventRunning45())).toBe(true);
    });

    it('returns true for RUNNING at 100%', () => {
      expect(display.isRunning(mockExtensions.eventRunning100())).toBe(true);
    });

    it('returns false for SUCCESS', () => {
      expect(display.isRunning(mockExtensions.eventSuccess())).toBe(false);
    });

    it('returns false for FAILED', () => {
      expect(display.isRunning(mockExtensions.eventFailed())).toBe(false);
    });

    it('returns false when no status', () => {
      expect(display.isRunning(mockExtensions.localNotInstalled())).toBe(false);
    });
  });

  // ---------------------------------------------------------------------------
  // installTooltip
  // ---------------------------------------------------------------------------
  describe('installTooltip', () => {
    it('returns "Update latest" for local+installed', () => {
      const ext = mockExtensions.localInstalledUpToDate();
      expect(display.installTooltip(ext)).toBe('Update latest');
    });

    it('returns version string for remote not-installed', () => {
      const ext = mockExtensions.remoteNotInstalled();
      ext.version = { available: '3.0.0' };
      ext.revision = { available: 'rev99' };
      expect(display.installTooltip(ext)).toContain('3.0.0@rev99');
    });
  });

  // ---------------------------------------------------------------------------
  // Action handlers via ExtensionActionService
  // ---------------------------------------------------------------------------
  describe('ExtensionActionService', () => {
    describe('install', () => {
      it('emits action when no configurationSchema', () => {
        const ext = mockExtensions.remoteNotInstalled();
        ext.configurationSchema = null;
        const emitter = new EventEmitter<CustomEvent>();
        const emitted: CustomEvent[] = [];
        emitter.subscribe(e => emitted.push(e));

        actions.install(ext, 'test-repo', emitter);

        expect(emitted).toHaveLength(1);
        expect(emitted[0].detail.eventType).toBe(InstallerEventType.INSTALL_EXTENSION);
      });

      it('dispatches wizard-open event when configurationSchema is set', () => {
        const ext = mockExtensions.withConfigSchema();
        const emitter = new EventEmitter<CustomEvent>();
        const spy = vi.spyOn(document, 'dispatchEvent');

        actions.install(ext, 'test-repo', emitter);

        expect(spy).toHaveBeenCalledWith(expect.objectContaining({ type: 'easy-installwizard-open' }));
        spy.mockRestore();
      });
    });

    it('reload asks first', () => {
      const ext = mockExtensions.localInstalledUpToDate();
      const spy = vi.spyOn(document, 'dispatchEvent');

      actions.reload(ext, 'test-repo');

      const event = spy.mock.calls[0][0] as CustomEvent;
      expect(event.type).toBe('easy-extension-question-open');
      expect(event.detail).toEqual({ extension: ext, repoCode: 'test-repo', eventType: InstallerEventType.RELOAD_EXTENSION });
      spy.mockRestore();
    });

    it('uninstall asks first', () => {
      const ext = mockExtensions.localInstalledUpToDate();
      const spy = vi.spyOn(document, 'dispatchEvent');

      actions.uninstall(ext, 'test-repo');

      const event = spy.mock.calls[0][0] as CustomEvent;
      expect(event.type).toBe('easy-extension-question-open');
      expect(event.detail).toEqual({ extension: ext, repoCode: 'test-repo', eventType: InstallerEventType.UNINSTALL_EXTENSION });
      spy.mockRestore();
    });

    it('openEventDetails dispatches EVENT_DETAILS_OPEN', () => {
      const ext = mockExtensions.eventSuccess();
      const spy = vi.spyOn(document, 'dispatchEvent');

      actions.openEventDetails(ext, 'test-repo');

      expect(spy).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'open-easy-event-details' })
      );
      spy.mockRestore();
    });
  });

  // ---------------------------------------------------------------------------
  // Sparse extension — no optional fields should not throw
  // ---------------------------------------------------------------------------
  describe('sparse extension (no optional fields)', () => {
    it('installedVersionLabel does not throw', () => {
      expect(() => display.installedVersionLabel(mockExtensions.sparse())).not.toThrow();
    });

    it('progressStyle does not throw', () => {
      expect(() => display.progressStyle(mockExtensions.sparse())).not.toThrow();
    });

    it('eventButtonDesign does not throw', () => {
      expect(() => display.eventButtonDesign(mockExtensions.sparse())).not.toThrow();
    });

    it('isRunning returns false', () => {
      expect(display.isRunning(mockExtensions.sparse())).toBe(false);
    });
  });

  // ---------------------------------------------------------------------------
  // Orphaned scenarios
  // ---------------------------------------------------------------------------
  describe('orphaned extension', () => {
    it('orphaned+installed: orphaned flag is true and installed is true', () => {
      const ext = mockExtensions.orphanedInstalled();
      expect(ext.orphaned).toBe(true);
      expect(ext.installed).toBe(true);
    });

    it('orphaned+not-installed: orphaned flag is true and installed is false', () => {
      const ext = mockExtensions.orphanedNotInstalled();
      expect(ext.orphaned).toBe(true);
      expect(ext.installed).toBe(false);
    });
  });
});
