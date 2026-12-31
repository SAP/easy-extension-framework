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
 * Installer event types for Easy Extension operations
 */
export const InstallerEventType = {
  UPDATE_REPOSITORY: 'UPDATE_REPOSITORY',
  INSTALL_EXTENSION: 'INSTALL_EXTENSION',
  RELOAD_EXTENSION: 'REINSTALL_EXTENSION',
  UNINSTALL_EXTENSION: 'UNINSTALL_EXTENSION',
  INSTALL_REPOSITORY: 'INSTALL_REPOSITORY',
  RELOAD_REPOSITORY: 'REINSTALL_REPOSITORY',
  UNINSTALL_REPOSITORY: 'UNINSTALL_REPOSITORY',
} as const;

export type InstallerEventTypeValue = (typeof InstallerEventType)[keyof typeof InstallerEventType];

export const InstallerEventTypeTextMapping: Record<string, string> = {
  UPDATE_REPOSITORY: 'Update Repository',
  INSTALL_EXTENSION: 'Install Extension',
  RELOAD_EXTENSION: 'Reload Extension',
  UNINSTALL_EXTENSION: 'Uninstall Extension',
  INSTALL_REPOSITORY: 'Install All Extensions',
  RELOAD_REPOSITORY: 'Reload All Extensions',
  UNINSTALL_REPOSITORY: 'Uninstall All Extensions',
};
