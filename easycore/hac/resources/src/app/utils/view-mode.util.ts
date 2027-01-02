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

export type ViewMode = 'table' | 'grid';

const KEY = 'easy.view';

/** The view that the user has chosen last in this browser */
export function readViewMode(): ViewMode {
  try {
    return localStorage.getItem(KEY) === 'table' ? 'table' : 'grid';
  } catch {
    // The browser can forbid to keep something
    return 'grid';
  }
}

export function keepViewMode(mode: ViewMode): void {
  try {
    localStorage.setItem(KEY, mode);
  } catch {
    // Then the choice only lasts as long as the page
  }
}
