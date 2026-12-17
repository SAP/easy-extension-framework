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
import { ExtensionDisplayService } from './extension-display.service';
import { createMockExtension } from '../../test-utils';

describe('ExtensionDisplayService', () => {
  let service: ExtensionDisplayService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ExtensionDisplayService);
  });

  afterEach(() => TestBed.resetTestingModule());

  describe('installDesign', () => {
    it('returns Positive (green) when not installed', () => {
      expect(service.installDesign(createMockExtension({ installed: false }))).toBe('Positive');
    });

    it('returns Positive (green) when installed and up-to-date (disabled state)', () => {
      const ext = createMockExtension({
        localRepo: false, installed: true,
        revision: { installed: 'same', available: 'same' },
      });
      expect(service.installDesign(ext)).toBe('Positive');
    });

    it('returns Emphasized (blue) when installed with update available', () => {
      const ext = createMockExtension({
        localRepo: false, installed: true,
        revision: { installed: 'old', available: 'new' },
      });
      expect(service.installDesign(ext)).toBe('Emphasized');
    });

    it('returns Emphasized (blue) for local+installed (sync)', () => {
      expect(service.installDesign(createMockExtension({ localRepo: true, installed: true }))).toBe('Emphasized');
    });
  });

  describe('installIcon', () => {
    it('returns "synchronize" for local+installed', () => {
      expect(service.installIcon(createMockExtension({ localRepo: true, installed: true }))).toBe('synchronize');
    });

    it('returns "download" for installed with different revision (update available)', () => {
      const ext = createMockExtension({
        localRepo: false, installed: true,
        revision: { installed: 'old', available: 'new' },
      });
      expect(service.installIcon(ext)).toBe('download');
    });

    it('returns "download" for not installed', () => {
      expect(service.installIcon(createMockExtension({ installed: false }))).toBe('download');
    });

    it('returns "download" for installed with same revision (up-to-date)', () => {
      const ext = createMockExtension({
        localRepo: false, installed: true,
        revision: { installed: 'same', available: 'same' },
      });
      expect(service.installIcon(ext)).toBe('download');
    });
  });

  describe('installTooltip', () => {
    it('returns "Update latest" for local+installed', () => {
      const ext = createMockExtension({ localRepo: true, installed: true });
      expect(service.installTooltip(ext)).toBe('Update latest');
    });

    it('returns version string for remote not-installed', () => {
      const ext = createMockExtension({ localRepo: false, installed: false, version: { available: '2.0.0' }, revision: { available: '5' } });
      expect(service.installTooltip(ext)).toContain('2.0.0@5');
    });

    it('returns version string for local not-installed', () => {
      const ext = createMockExtension({ localRepo: true, installed: false, version: { available: '1.0.0' }, revision: { available: 'r1' } });
      expect(service.installTooltip(ext)).toContain('1.0.0@r1');
    });
  });

  describe('installedVersionLabel', () => {
    it('returns "Local" for local repo', () => {
      expect(service.installedVersionLabel(createMockExtension({ localRepo: true }))).toBe('Local');
    });

    it('returns version@revision when remote and installed', () => {
      const ext = createMockExtension({ localRepo: false, installed: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(service.installedVersionLabel(ext)).toBe('1.0.0@3');
    });

    it('returns "-" when not installed', () => {
      expect(service.installedVersionLabel(createMockExtension({ localRepo: false, installed: false }))).toBe('-');
    });

    it('returns release tag for system repo with repoRelease', () => {
      const ext = createMockExtension({ localRepo: false, installed: true, system: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(service.installedVersionLabel(ext, 'v2.5.0')).toBe('v2.5.0');
    });

    it('falls back to version@revision for system repo without repoRelease', () => {
      const ext = createMockExtension({ localRepo: false, installed: true, system: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(service.installedVersionLabel(ext)).toBe('1.0.0@3');
    });

    it('falls back to version@revision for system repo with empty repoRelease', () => {
      const ext = createMockExtension({ localRepo: false, installed: true, system: true, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(service.installedVersionLabel(ext, '')).toBe('1.0.0@3');
    });

    it('returns version@revision for non-system repo even when repoRelease is provided', () => {
      const ext = createMockExtension({ localRepo: false, installed: true, system: false, version: { installed: '1.0.0' }, revision: { installed: '3' } });
      expect(service.installedVersionLabel(ext, 'v2.5.0')).toBe('1.0.0@3');
    });
  });

  describe('availableVersionLabel', () => {
    it('returns "Local" for local repo', () => {
      expect(service.availableVersionLabel(createMockExtension({ localRepo: true }))).toBe('Local');
    });

    it('returns version@revision for remote', () => {
      const ext = createMockExtension({ localRepo: false, version: { available: '2.0.0' }, revision: { available: 'r9' } });
      expect(service.availableVersionLabel(ext)).toBe('2.0.0@r9');
    });

    it('returns "-" when no available version', () => {
      const ext = createMockExtension({ localRepo: false, version: undefined, revision: undefined });
      expect(service.availableVersionLabel(ext)).toBe('-');
    });
  });

  describe('progressStyle', () => {
    it('returns Success for SUCCESS', () => { expect(service.progressStyle(createMockExtension({ lastEventStatus: 'SUCCESS' }))).toBe('Success'); });
    it('returns Error for FAILED', () => { expect(service.progressStyle(createMockExtension({ lastEventStatus: 'FAILED' }))).toBe('Error'); });
    it('returns Warning for WARNING', () => { expect(service.progressStyle(createMockExtension({ lastEventStatus: 'WARNING' }))).toBe('Warning'); });
    it('returns Information for RUNNING', () => { expect(service.progressStyle(createMockExtension({ lastEventStatus: 'RUNNING' }))).toBe('Information'); });
    it('returns Information for unknown', () => { expect(service.progressStyle(createMockExtension({ lastEventStatus: undefined }))).toBe('Information'); });
  });

  describe('eventButtonDesign', () => {
    it('returns Positive for SUCCESS', () => { expect(service.eventButtonDesign(createMockExtension({ lastEventStatus: 'SUCCESS' }))).toBe('Positive'); });
    it('returns Negative for FAILED', () => { expect(service.eventButtonDesign(createMockExtension({ lastEventStatus: 'FAILED' }))).toBe('Negative'); });
    it('returns Default for undefined', () => { expect(service.eventButtonDesign(createMockExtension({ lastEventStatus: undefined }))).toBe('Default'); });
  });

  describe('isRunning', () => {
    it('returns true for RUNNING', () => { expect(service.isRunning(createMockExtension({ lastEventStatus: 'RUNNING' }))).toBe(true); });
    it('returns false for SUCCESS', () => { expect(service.isRunning(createMockExtension({ lastEventStatus: 'SUCCESS' }))).toBe(false); });
    it('returns false for undefined', () => { expect(service.isRunning(createMockExtension({ lastEventStatus: undefined }))).toBe(false); });
  });
});
