import { describe, it, expect } from 'vitest';
import {
  DESIGN_BY_STATUS,
  PROGRESS_STYLE_BY_STATUS,
  TASK_NAME_MAPPING,
  COLOR_SCHEME_BY_STATUS,
  BADGE_ICON_BY_STATUS,
  type EventStatus,
} from './ui-enums';
import { expectAllValuesNonEmpty } from '../../test-utils';

describe('ui-enums', () => {
  describe('DESIGN_BY_STATUS', () => {
    it('should map all event statuses to design types', () => {
      expect(DESIGN_BY_STATUS.CREATED).toBe('Default');
      expect(DESIGN_BY_STATUS.SUCCESS).toBe('Positive');
      expect(DESIGN_BY_STATUS.RUNNING).toBe('Information');
      expect(DESIGN_BY_STATUS.WARNING).toBe('Attention');
      expect(DESIGN_BY_STATUS.FAILED).toBe('Negative');
    });

    it('should have entries for all possible statuses', () => {
      const expectedStatuses: EventStatus[] = ['CREATED', 'SUCCESS', 'RUNNING', 'WARNING', 'FAILED'];
      const actualStatuses = Object.keys(DESIGN_BY_STATUS);

      expect(actualStatuses).toEqual(expect.arrayContaining(expectedStatuses));
      expect(actualStatuses).toHaveLength(expectedStatuses.length);
    });
  });

  describe('PROGRESS_STYLE_BY_STATUS', () => {
    it('should map status to progress value states', () => {
      expect(PROGRESS_STYLE_BY_STATUS.SUCCESS).toBe('Success');
      expect(PROGRESS_STYLE_BY_STATUS.WARNING).toBe('Warning');
      expect(PROGRESS_STYLE_BY_STATUS.RUNNING).toBe('Information');
      expect(PROGRESS_STYLE_BY_STATUS.FAILED).toBe('Error');
    });
  });

  describe('TASK_NAME_MAPPING', () => {
    it('should provide human-readable names for task types', () => {
      expect(TASK_NAME_MAPPING.GENERIC).toBe('Generic');
      expect(TASK_NAME_MAPPING.UPDATEREPOSITORY).toBe('Update Repository');
      expect(TASK_NAME_MAPPING.VALIDATION).toBe('Validation');
      expect(TASK_NAME_MAPPING.EXTENSIONCOPY).toBe('Copy Extension');
      expect(TASK_NAME_MAPPING.IMPEXIMPORT).toBe('ImpEx Import');
    });

    it('should have mappings for all task types', () => {
      const taskTypes = Object.keys(TASK_NAME_MAPPING);
      expect(taskTypes.length).toBeGreaterThan(10);
      expect(taskTypes).toContain('GENERIC');
      expect(taskTypes).toContain('LOADBEANS');
      expect(taskTypes).toContain('BACKOFFICECONFIGUPDATE');
    });

    it('should not have empty values', () => {
      expectAllValuesNonEmpty(TASK_NAME_MAPPING);
    });
  });

  describe('COLOR_SCHEME_BY_STATUS', () => {
    it('should map status to color scheme numbers', () => {
      expect(COLOR_SCHEME_BY_STATUS.SUCCESS).toBe(8);
      expect(COLOR_SCHEME_BY_STATUS.RUNNING).toBe(5);
      expect(COLOR_SCHEME_BY_STATUS.FAILED).toBe(4);
    });

    it('should use valid UI5 color scheme values', () => {
      const values = Object.values(COLOR_SCHEME_BY_STATUS);
      values.forEach((value) => {
        expect(value).toBeGreaterThanOrEqual(1);
        expect(value).toBeLessThanOrEqual(10);
      });
    });
  });

  describe('BADGE_ICON_BY_STATUS', () => {
    it('should map status to icon names', () => {
      expect(BADGE_ICON_BY_STATUS.SUCCESS).toBe('accept');
      expect(BADGE_ICON_BY_STATUS.RUNNING).toBe('pending');
      expect(BADGE_ICON_BY_STATUS.FAILED).toBe('decline');
    });

    it('should use valid icon names', () => {
      expectAllValuesNonEmpty(BADGE_ICON_BY_STATUS);
    });
  });
});
