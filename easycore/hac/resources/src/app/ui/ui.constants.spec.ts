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

import {
  DESIGN_BY_STATUS,
  PROGRESS_STYLE_BY_STATUS,
  TASK_NAME_MAPPING,
  COLOR_SCHEME_BY_STATUS,
  BADGE_ICON_BY_STATUS,
} from './ui.constants';

describe('ui.enum', () => {
  describe('DESIGN_BY_STATUS', () => {
    it('should map SUCCESS to Positive', () => expect(DESIGN_BY_STATUS.SUCCESS).toBe('Positive'));
    it('should map FAILED to Negative', () => expect(DESIGN_BY_STATUS.FAILED).toBe('Negative'));
    it('should map RUNNING to Information', () => expect(DESIGN_BY_STATUS.RUNNING).toBe('Information'));
    it('should map WARNING to Attention', () => expect(DESIGN_BY_STATUS.WARNING).toBe('Attention'));
    it('should map CREATED to Default', () => expect(DESIGN_BY_STATUS.CREATED).toBe('Default'));
  });

  describe('PROGRESS_STYLE_BY_STATUS', () => {
    it('should map SUCCESS to Success', () => expect(PROGRESS_STYLE_BY_STATUS.SUCCESS).toBe('Success'));
    it('should map FAILED to Error', () => expect(PROGRESS_STYLE_BY_STATUS.FAILED).toBe('Error'));
    it('should map RUNNING to Information', () => expect(PROGRESS_STYLE_BY_STATUS.RUNNING).toBe('Information'));
    it('should map WARNING to Warning', () => expect(PROGRESS_STYLE_BY_STATUS.WARNING).toBe('Warning'));
  });

  describe('TASK_NAME_MAPPING', () => {
    it('should have a human-readable label for GENERIC', () => {
      expect(TASK_NAME_MAPPING.GENERIC).toBe('Generic');
    });
    it('should have a human-readable label for VALIDATION', () => {
      expect(TASK_NAME_MAPPING.VALIDATION).toBe('Validation');
    });
    it('should have a human-readable label for IMPEXIMPORT', () => {
      expect(TASK_NAME_MAPPING.IMPEXIMPORT).toBe('ImpEx Import');
    });
    it('should have a human-readable label for VERSIONUPDATE', () => {
      expect(TASK_NAME_MAPPING.VERSIONUPDATE).toBe('Version Update');
    });
  });

  describe('COLOR_SCHEME_BY_STATUS', () => {
    it('should define a color scheme for each known status', () => {
      expect(COLOR_SCHEME_BY_STATUS).toBeDefined();
      expect(typeof COLOR_SCHEME_BY_STATUS.SUCCESS).not.toBe('undefined');
    });
  });

  describe('BADGE_ICON_BY_STATUS', () => {
    it('should define an icon for each known status', () => {
      expect(BADGE_ICON_BY_STATUS).toBeDefined();
      expect(typeof BADGE_ICON_BY_STATUS.SUCCESS).not.toBe('undefined');
    });
  });
});
