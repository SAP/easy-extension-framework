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
import { Injectable, inject } from '@angular/core';
import { EasyHacApiService } from './easy-hac-api.service';

/**
 * Base service class providing a shared EasyHacApiService via Angular DI.
 */
@Injectable()
export abstract class BaseService {
  protected readonly easyHacApiService = inject(EasyHacApiService);
}
