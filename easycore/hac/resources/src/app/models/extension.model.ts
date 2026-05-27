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
 * Represents a single Easy Extension as returned by the backend API.
 */
export interface Extension {
  code: string;
  id: string;
  name: string;
  description?: string;
  version?: {
    available?: string;
    installed?: string;
  };
  revision?: {
    available?: string;
    installed?: string;
  };
  installedVersion?: string;
  lastEventStatus?: string;
  lastEventId?: string;
  progressPercentage?: string;
  thumbnail?: string;
  installed?: boolean;
  orphaned?: boolean;
  localRepo?: boolean;
  repoCode?: string;
  configurationSchema?: any;
  tags?: string[];
  authors?: string[];
  [key: string]: any;
}
