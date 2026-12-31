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
 * Angular service for managing Easy Event operations.
 */
@Injectable({ providedIn: 'root' })
export class EasyEventService extends BaseService {
  /**
   * Get event details for a specific extension in a repository
   * @param repository - The repository code
   * @param extension - The extension code
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the event details
   */
  getEventDetails(repository: string, extension: string, context: string, headers: Headers) {
    const url = `${context}/easyhac/event/latest/extension/${extension}/repository/${repository}`;
    return this.easyHacApiService.get(url, headers);
  }

  getNodeStatusForExtension(repository: string, extension: string, context: string, headers: Headers) {
    const url = `${context}/easyhac/event/node-status/extension/${extension}/repository/${repository}`;
    return this.easyHacApiService.get(url, headers);
  }

  /**
   * Get the details of an event
   * @param eventId - The event id
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   */
  getEvent(eventId: string, context: string, headers: Headers) {
    return this.easyHacApiService.get(`${context}/easyhac/event/${encodeURIComponent(eventId)}`, headers);
  }
}
