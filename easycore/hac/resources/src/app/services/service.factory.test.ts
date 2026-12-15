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

import { describe, it, expect, beforeEach, vi } from 'vitest';
import { ServiceFactory } from './service.factory';

vi.mock('@angular/core', () => ({
  Injectable: () => () => {},
  inject: vi.fn(),
}));

describe('ServiceFactory', () => {
  beforeEach(() => {
    // Reset the singleton between tests
    (ServiceFactory as any).apiService = null;
  });

  describe('getApiService', () => {
    it('should return an instance of EasyHacApiService', () => {
      const service = ServiceFactory.getApiService();

      expect(service).toBeDefined();
      expect(service).toHaveProperty('get');
      expect(service).toHaveProperty('post');
      expect(service).toHaveProperty('postEntity');
    });

    it('should return the same instance on multiple calls (singleton)', () => {
      const service1 = ServiceFactory.getApiService();
      const service2 = ServiceFactory.getApiService();

      expect(service1).toBe(service2);
    });

    it('should create only one instance', () => {
      const service1 = ServiceFactory.getApiService();
      const service2 = ServiceFactory.getApiService();
      const service3 = ServiceFactory.getApiService();

      expect(service1).toBe(service2);
      expect(service2).toBe(service3);
    });
  });
});
