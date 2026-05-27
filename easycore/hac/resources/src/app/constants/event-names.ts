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
 * DOM custom event names used for cross-component communication.
 * Centralised here to prevent typos and make event flow searchable.
 */
export const AppEvent = {
  /** Fired by ExtensionRowComponent to open the install wizard dialog. */
  INSTALL_WIZARD_OPEN: 'easy-installwizard-open',
  /** Fired by ExtensionRowComponent to open the event-details dialog. */
  EVENT_DETAILS_OPEN: 'open-easy-event-details',
  /** Fired by EasyInstallWizardComponent after the user confirms installation. */
  EXTENSION_REFRESH: 'easy-refresh-extension',
} as const;

export type AppEventName = (typeof AppEvent)[keyof typeof AppEvent];
