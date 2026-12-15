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

/**
 * Base API service for making HTTP requests to Easy HAC endpoints.
 */
@Injectable({ providedIn: 'root' })
export class EasyHacApiService {
  /**
   * Handle the response from a fetch request
   * @param response - The Response object from fetch
   * @returns Promise resolving to the parsed JSON data
   * @throws Error with response details if the request was not successful
   */
  private async handleResponse<T>(response: Response): Promise<T> {
    if (response.ok) {
      return response.json();
    }
    let errorBody: unknown;
    try {
      errorBody = await response.json();
    } catch {
      errorBody = { message: response.statusText };
    }
    const error = new Error('Network response was not ok');
    (error as any).response = errorBody;
    (error as any).status = response.status;
    throw error;
  }

  /**
   * Perform a GET request
   * @param url - The URL to fetch
   * @param headers - Request headers (should include CSRF token)
   * @returns Promise resolving to the response data
   */
  async get<T = any>(url: string, headers: Headers, signal?: AbortSignal): Promise<T> {
    const response = await fetch(url, { method: 'GET', headers, signal });
    return this.handleResponse<T>(response);
  }

  /**
   * Perform a POST request without a body
   * @param url - The URL to fetch
   * @param headers - Request headers (should include CSRF token)
   * @returns Promise resolving to the response data
   */
  async post<T = any>(url: string, headers: Headers): Promise<T> {
    const response = await fetch(url, { method: 'POST', headers });
    return this.handleResponse<T>(response);
  }

  /**
   * Perform a POST request with a JSON body
   * @param url - The URL to fetch
   * @param headers - Request headers (should include CSRF token)
   * @param entity - The JSON string to send as the request body
   * @returns Promise resolving to the response data
   */
  async postEntity<T = any>(url: string, headers: Headers, entity: string): Promise<T> {
    // Content-Type is handled here at the service layer, not in UI components
    headers.append('Content-Type', 'application/json');
    const response = await fetch(url, { method: 'POST', headers, body: entity });
    return this.handleResponse<T>(response);
  }
}
