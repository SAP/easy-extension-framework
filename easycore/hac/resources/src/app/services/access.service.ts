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
 * What the current user may do. The server tells it with the repositories, and checks it again for each action.
 */
@Injectable({ providedIn: 'root' })
export class AccessService {
  /** The user may look, but not change anything */
  readOnly = false;
}
