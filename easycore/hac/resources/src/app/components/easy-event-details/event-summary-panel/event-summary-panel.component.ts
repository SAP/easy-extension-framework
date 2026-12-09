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
import { COLOR_SCHEME_BY_STATUS, BADGE_ICON_BY_STATUS } from '../../../ui';
import { TranslatePipe } from '../../../i18n';
import { TranslationService } from '../../../i18n/translation.service';

@Component({
  selector: 'app-event-summary-panel',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './event-summary-panel.component.html',
  styles: [`
    .ev-status-banner {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.75rem 0 0.5rem;
      border-bottom: 1px solid var(--sapGroup_TitleBorderColor, #e5e5e5);
      margin-bottom: 0.75rem;
    }
    .ev-extension-name {
      font-size: var(--sapFontHeader5Size);
      font-weight: 600;
      color: var(--sapTextColor);
    }
    .ev-version-badge {
      font-size: var(--sapFontSmallSize);
      color: var(--sapContent_LabelColor);
      background: var(--sapNeutralBackground);
      border-radius: 4px;
      padding: 1px 6px;
    }
    .ev-summary-grid {
      display: grid;
      grid-template-columns: 160px 1fr;
      gap: 0.35rem 1rem;
      align-items: baseline;
      padding-bottom: 0.25rem;
    }
    .ev-label {
      font-weight: 600;
      font-size: var(--sapFontSmallSize);
      color: var(--sapContent_LabelColor);
      white-space: nowrap;
    }
    .ev-value {
      font-size: var(--sapFontSize);
      color: var(--sapTextColor);
      word-break: break-word;
    }
    .ev-mono {
      font-family: var(--sapCodeFontFamily, monospace);
      font-size: var(--sapFontSmallSize);
    }
  `],
})
export class EventSummaryPanelComponent {
  @Input() eventData: any;

  readonly colorSchemeByStatus = COLOR_SCHEME_BY_STATUS;
  readonly badgeIconByStatus = BADGE_ICON_BY_STATUS;
  private readonly translationService = inject(TranslationService);

  formatEventType(type: string): string {
    const key = `eventType.${type}`;
    const translated = this.translationService.translate(key);
    return translated === key ? type : translated;
  }

  formatDate(iso: string | null | undefined): string {
    if (!iso) return '—';
    try {
      return new Intl.DateTimeFormat(undefined, {
        day: '2-digit', month: 'short', year: 'numeric',
        hour: '2-digit', minute: '2-digit', second: '2-digit',
        hour12: false, timeZoneName: 'short',
      }).format(new Date(iso));
    } catch {
      return iso;
    }
  }
}
