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

import { ServiceFactory } from './service.factory';
import { EasyHacApiService } from './common/easy-hac-api.service';

describe('ServiceFactory', () => {
  beforeEach(() => {
    // Reset the singleton between tests
    (ServiceFactory as any).apiService = null;
  });

  it('returns an EasyHacApiService instance', () => {
    expect(ServiceFactory.getApiService()).toBeInstanceOf(EasyHacApiService);
  });

  it('returns the same instance on repeated calls (singleton)', () => {
    const first = ServiceFactory.getApiService();
    const second = ServiceFactory.getApiService();
    expect(first).toBe(second);
  });

  it('creates a new instance after reset', () => {
    const first = ServiceFactory.getApiService();
    (ServiceFactory as any).apiService = null;
    const second = ServiceFactory.getApiService();
    expect(first).not.toBe(second);
  });
});
