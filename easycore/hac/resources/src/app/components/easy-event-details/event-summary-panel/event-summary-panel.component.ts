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
import { COLOR_SCHEME_BY_STATUS, BADGE_ICON_BY_STATUS } from '../../../ui';
import { TranslatePipe } from '../../../i18n';

@Component({
  selector: 'app-event-summary-panel',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './event-summary-panel.component.html',
})
export class EventSummaryPanelComponent {
  @Input() eventData: any;

  readonly colorSchemeByStatus = COLOR_SCHEME_BY_STATUS;
  readonly badgeIconByStatus = BADGE_ICON_BY_STATUS;
}
