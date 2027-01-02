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

import { Injectable, signal } from '@angular/core';

/** The same width as in _pages.scss */
const NARROW = '(max-width: 799px)';

/** How much room the page has */
@Injectable({ providedIn: 'root' })
export class ScreenService {
  /** Too narrow for a table, so dialogs fill the screen */
  readonly narrow = signal(false);

  constructor() {
    const query = window.matchMedia?.(NARROW);
    if (!query) return;
    this.narrow.set(query.matches);
    query.addEventListener('change', ({ matches }) => this.narrow.set(matches));
  }
}
