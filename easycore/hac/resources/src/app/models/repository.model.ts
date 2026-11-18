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
import type { Extension } from './extension.model';

export interface Repository {
  code: string;
  name: string;
  url?: string;
  validated: boolean;
  description?: string;
  extensions?: Extension[];
  system?: boolean;
  release?: string;
  [key: string]: unknown;
}

export interface InstallerResponse {
  success: boolean;
  eventId?: string;
  message?: string;
  [key: string]: unknown;
}
