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

import { getErrorMessage, handleApiError } from './error.util';

describe('error.util', () => {
  afterEach(() => jest.restoreAllMocks());

  describe('getErrorMessage', () => {
    it('returns response.message when present', () => {
      expect(getErrorMessage({ response: { message: 'Server error' } }, 'default')).toBe('Server error');
    });

    it('returns error.message when response.message is absent', () => {
      expect(getErrorMessage({ message: 'Network error' }, 'default')).toBe('Network error');
    });

    it('returns defaultMessage when error has no message fields', () => {
      expect(getErrorMessage({}, 'default msg')).toBe('default msg');
    });

    it('returns defaultMessage when error is null', () => {
      expect(getErrorMessage(null, 'fallback')).toBe('fallback');
    });
  });

  describe('handleApiError', () => {
    it('logs the error via console.error', () => {
      const spy = jest.spyOn(console, 'error').mockImplementation(() => {});
      handleApiError({ message: 'fail' }, 'MyContext', 'default');
      expect(spy).toHaveBeenCalledWith('[MyContext] Error:', { message: 'fail' });
    });

    it('returns the extracted error message', () => {
      jest.spyOn(console, 'error').mockImplementation(() => {});
      const result = handleApiError({ message: 'oops' }, 'Ctx', 'default');
      expect(result).toBe('oops');
    });

    it('returns defaultMessage when error is null', () => {
      jest.spyOn(console, 'error').mockImplementation(() => {});
      const result = handleApiError(null, 'Ctx', 'fallback');
      expect(result).toBe('fallback');
    });
  });
});
