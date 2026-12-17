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
  Input,
  Output,
  EventEmitter,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
} from '@angular/core';
import { Extension } from '../../models';
import { ExtensionCardComponent } from '../extension-card/extension-card.component';
import { TranslatePipe } from '../../i18n';

@Component({
  selector: 'app-extension-grid',
  standalone: true,
  imports: [ExtensionCardComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-grid.component.html',
  styleUrl: './extension-grid.component.scss',
})
export class ExtensionGridComponent {
  @Input() extensions: Extension[] = [];
  @Input() repoCode = '';
  @Input() repoSystem = false;
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  handleAction(event: CustomEvent): void {
    this.action.emit(event);
  }
}
