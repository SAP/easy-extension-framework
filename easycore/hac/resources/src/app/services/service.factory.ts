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
 * Service factory for creating singleton service instances
 */
import { EasyHacApiService } from './common/easy-hac-api.service';

export class ServiceFactory {
  private static apiService: EasyHacApiService | null = null;

  /**
   * Get the singleton instance of EasyHacApiService
   * @returns The EasyHacApiService instance
   */
  static getApiService(): EasyHacApiService {
    if (!this.apiService) {
      this.apiService = new EasyHacApiService();
    }
    return this.apiService;
  }
}
