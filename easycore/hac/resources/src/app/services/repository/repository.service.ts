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
 * Angular service for managing Easy Repositories.
 */
@Injectable({ providedIn: 'root' })
export class RepositoryService extends BaseService {
  /**
   * Get all configured repositories
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the list of repositories
   */
  async getRepositories(context: string, headers: Headers) {
    const url = `${context}/easyhac/repositories/list`;
    return this.easyHacApiService.get(url, headers);
  }

  /**
   * Update a repository from remote
   * @param repositoryCode - The repository code
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the response
   */
  updateRepository(repositoryCode: string, context: string, headers: Headers) {
    const url = `${context}/easyhac/repositories/${repositoryCode}/update`;
    return this.easyHacApiService.post(url, headers);
  }

  /**
   * Get the available release versions (git tags) a system repository can be upgraded to.
   * @param repositoryCode - The repository code
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the list of release tags
   */
  async getReleases(repositoryCode: string, context: string, headers: Headers) {
    const url = `${context}/easyhac/repositories/${repositoryCode}/releases`;
    return this.easyHacApiService.get(url, headers);
  }
}
