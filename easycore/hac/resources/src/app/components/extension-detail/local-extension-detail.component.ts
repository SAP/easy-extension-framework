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
import {
  Component,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
} from '@angular/core';
import { MessagesComponent } from '../messages/messages.component';
import { TranslatePipe } from '../../i18n';
import { AbstractExtensionDetailComponent } from './abstract-extension-detail.component';

@Component({
  selector: 'app-local-extension-detail',
  standalone: true,
  imports: [MessagesComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './local-extension-detail.component.html',
  styleUrl: './extension-detail.component.scss',
})
export class LocalExtensionDetailComponent extends AbstractExtensionDetailComponent {
  handleInstallClick(): void {
    this.actions.install(this.liveExtension, this.repoCode, this.action);
  }
}
