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
  styles: [`
    .ext-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
      gap: 16px;
      padding: 1rem 0;
      box-sizing: border-box;
    }
    @media (max-width: 599px) {
      .ext-grid {
        grid-template-columns: repeat(2, 1fr);
        gap: 8px;
      }
    }
    .ext-grid-no-data {
      grid-column: 1 / -1;
      text-align: center;
      padding: 2rem;
      color: var(--sapContent_LabelColor);
    }
  `],
})
export class ExtensionGridComponent {
  @Input() extensions: Extension[] = [];
  @Input() repoCode = '';
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  handleAction(event: CustomEvent): void {
    this.action.emit(event);
  }
}
