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
})
export class NodeLogDetailComponent {
  @Input() logsByNode: any;

  readonly designByStatus = DESIGN_BY_STATUS;
  readonly colorSchemeByStatus = COLOR_SCHEME_BY_STATUS;
  readonly badgeIconByStatus = BADGE_ICON_BY_STATUS;
}
