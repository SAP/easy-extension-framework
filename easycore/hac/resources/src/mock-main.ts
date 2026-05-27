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

/*
 * Mock entry point — starts MSW before bootstrapping the Angular application.
 * Used only in development via `npm run serve:mock`.
 * Do NOT import this file from production code.
 */
import { startMocking } from './mocks/browser';

startMocking()
  .then(() => import('./main'))
  .catch((err) => {
    console.error('[MSW] Failed to start mock service worker, booting app without mocks:', err);
    import('./main');
  });
