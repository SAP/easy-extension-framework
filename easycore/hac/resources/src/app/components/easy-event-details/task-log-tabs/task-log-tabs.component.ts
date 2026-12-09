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
  styles: [`
    .task-tabs {
      margin-top: 0.75rem;
    }
    .task-log-output {
      margin: 0;
      padding: 0.75rem 1rem;
      background: var(--sapCodeEditor_Background, #1e1e1e);
      color: var(--sapCodeEditor_TextColor, #d4d4d4);
      font-family: var(--sapCodeFontFamily, 'Courier New', monospace);
      font-size: var(--sapFontSmallSize, 12px);
      line-height: 1.6;
      border-radius: 4px;
      max-height: 260px;
      overflow-y: auto;
      white-space: pre-wrap;
      word-break: break-all;
    }
    .task-log-line--error {
      color: var(--sapNegativeColor, #ff4d4f);
      font-weight: 600;
    }
    .task-log-line--warn {
      color: var(--sapCriticalColor, #e8a000);
    }
    .task-log-line--success {
      color: var(--sapPositiveColor, #36a41d);
    }
    .task-log-empty {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      padding: 0.75rem 0;
      color: var(--sapContent_LabelColor);
      font-size: var(--sapFontSize);
    }
  `],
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
