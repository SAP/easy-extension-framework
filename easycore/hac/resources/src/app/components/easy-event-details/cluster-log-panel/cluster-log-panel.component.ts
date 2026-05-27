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
import { NodeLogDetailComponent } from '../node-log-detail/node-log-detail.component';
import { TranslatePipe } from '../../../i18n';
import { TranslationService } from '../../../i18n/translation.service';

@Component({
  selector: 'app-cluster-log-panel',
  standalone: true,
  imports: [NodeLogDetailComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './cluster-log-panel.component.html',
})
export class ClusterLogPanelComponent {
  @Input() clusterLogData: Record<string, any[]> | null = null;

  readonly designByStatus = DESIGN_BY_STATUS;
  private readonly translationService = inject(TranslationService);

  objectKeys(obj: any): string[] {
    return obj ? Object.keys(obj) : [];
  }

  getNodeTypeHeaderText(nodeType: string): string {
    return this.translationService.translate('clusterLog.nodeTypeHeader', { nodeType });
  }

  getNodeTypeStatus(clusterLogsByNodeType: any[]): string {
    let status = 'SUCCESS';
    clusterLogsByNodeType.forEach((logsByNode) => {
      if (status !== 'FAILED') status = logsByNode.status;
    });
    return status;
  }
}
