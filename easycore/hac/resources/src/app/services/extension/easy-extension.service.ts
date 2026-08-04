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
import { Injectable } from '@angular/core';
import { BaseService } from '../common';

/**
 * Angular service for managing Easy Extensions.
 */
@Injectable({ providedIn: 'root' })
export class EasyExtensionService extends BaseService {
  /**
   * Get all extensions for a specific repository
   * @param repositoryCode - The repository code
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the list of extensions
   */
  getExtensionsForRepository(repositoryCode: string, context: string, headers: Headers, signal?: AbortSignal) {
    const url = `${context}/easyhac/repositories/${repositoryCode}/extensions`;
    return this.easyHacApiService.get(url, headers, signal);
  }
}
