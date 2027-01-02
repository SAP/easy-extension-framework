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
  /** Allows to install, reload or uninstall all extensions with one action */
  bulkOperationsEnabled?: boolean;
  /** The event that currently processes all extensions */
  runningEventId?: string;
  /** The user may look, but not change anything */
  readOnly?: boolean;
  /** The last update from the source, nothing if there was none */
  lastUpdateEventId?: string | null;
  lastUpdateStatus?: string | null;
  lastUpdateTime?: string | number | null;
  [key: string]: unknown;
}

/** What an action for all extensions of a repository would do */
export interface RepositoryOperationPlan {
  /** In the order in which they are processed */
  extensions: { id: string; name?: string; installedVersion?: string; availableVersion?: string; problems?: string[] }[];
  /** All reasons why the action is not possible, also those of the extensions */
  problems: string[];
}

export interface InstallerResponse {
  success: boolean;
  eventId?: string;
  message?: string;
  [key: string]: unknown;
}
