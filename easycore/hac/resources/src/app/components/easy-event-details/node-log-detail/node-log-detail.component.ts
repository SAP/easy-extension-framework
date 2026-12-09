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

import { Component, Input, ViewEncapsulation, CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { DESIGN_BY_STATUS, COLOR_SCHEME_BY_STATUS, BADGE_ICON_BY_STATUS } from '../../../ui';
import { TaskLogTabsComponent } from '../task-log-tabs/task-log-tabs.component';
import { TranslatePipe } from '../../../i18n';

@Component({
  selector: 'app-node-log-detail',
  standalone: true,
  imports: [TaskLogTabsComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './node-log-detail.component.html',
  styles: [`
    .node-detail-grid {
      display: grid;
      grid-template-columns: 140px 1fr;
      gap: 0.35rem 1rem;
      align-items: baseline;
      padding: 0.5rem 0 0.75rem;
    }
    .node-label {
      font-weight: 600;
      font-size: var(--sapFontSmallSize);
      color: var(--sapContent_LabelColor);
      white-space: nowrap;
    }
    .node-value {
      font-size: var(--sapFontSize);
      color: var(--sapTextColor);
      word-break: break-word;
    }
    .node-mono {
      font-family: var(--sapCodeFontFamily, monospace);
      font-size: var(--sapFontSmallSize);
    }
  `],
})
export class NodeLogDetailComponent {
  @Input() logsByNode: any;

  readonly designByStatus = DESIGN_BY_STATUS;
  readonly colorSchemeByStatus = COLOR_SCHEME_BY_STATUS;
  readonly badgeIconByStatus = BADGE_ICON_BY_STATUS;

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
