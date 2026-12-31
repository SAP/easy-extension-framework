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
import type { EventStatus } from '../ui';

export interface Extension {
  code: string;
  id: string;
  name: string;
  description?: string;
  version?: { available?: string; installed?: string };
  revision?: { available?: string; installed?: string };
  lastEventStatus?: EventStatus;
  lastEventId?: string;
  progressPercentage?: string;
  thumbnail?: string;
  installed?: boolean;
  /** Not installed, or another version or commit is available */
  installationNeeded?: boolean;
  orphaned?: boolean;
  localRepo?: boolean;
  system?: boolean;
  systemLocked?: boolean;
  repoCode?: string;
  configurationSchema?: Record<string, unknown> | null;
  tags?: string[];
  authors?: string[];
  [key: string]: unknown;
}
