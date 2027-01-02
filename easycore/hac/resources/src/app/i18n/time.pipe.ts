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

import { Pipe, PipeTransform } from '@angular/core';
import { TranslationService } from './translation.service';

/** A time in the language of the texts */
@Pipe({
  name: 'time',
  standalone: true,
})
export class TimePipe implements PipeTransform {
  constructor(private readonly translationService: TranslationService) {}

  transform(time: string | number | Date | null | undefined): string {
    return this.translationService.formatTime(time);
  }
}
