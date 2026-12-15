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

import { Component, Input, ViewEncapsulation, CUSTOM_ELEMENTS_SCHEMA, inject } from '@angular/core';
import { DESIGN_BY_STATUS } from '../../../ui';
import { TranslatePipe } from '../../../i18n';
import { TranslationService } from '../../../i18n/translation.service';

@Component({
  selector: 'app-task-log-tabs',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './task-log-tabs.component.html',
  styleUrl: './task-log-tabs.component.scss',
})
export class TaskLogTabsComponent {
  @Input() taskLogs: Record<string, any> = {};

  readonly designByStatus = DESIGN_BY_STATUS;
  private readonly translationService = inject(TranslationService);

  objectKeys(obj: any): string[] {
    return obj ? Object.keys(obj) : [];
  }

  getTaskName(task: string): string {
    return this.translationService.translate(`task.${task}`);
  }

  getLineClass(line: string): string {
    const u = line.toUpperCase();
    if (u.includes('ERROR') || u.includes('EXCEPTION') || u.includes('FAILED')) return 'task-log-line--error';
    if (u.includes('WARN')) return 'task-log-line--warn';
    if (u.includes('SUCCESS') || u.includes('COMPLETED')) return 'task-log-line--success';
    return '';
  }
}
