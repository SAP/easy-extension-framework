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
  OnChanges,
  SimpleChanges,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
} from '@angular/core';
import { Extension } from '../../models';
import { ExtensionRowComponent } from '../extension-row/extension-row.component';
import { TranslatePipe } from '../../i18n';
import { createLogger } from '../../utils';

@Component({
  selector: 'app-extension-list',
  standalone: true,
  imports: [ExtensionRowComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-list.component.html',
  styles: [`
    .ext-list {
      border: 1px solid var(--sapList_BorderColor);
      border-radius: 4px;
      overflow: hidden;
      display: flex;
      flex-direction: column;
    }
    .ext-list-header {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.5rem 0.75rem;
      background: var(--sapList_HeaderBackground);
      border-bottom: 2px solid var(--sapList_BorderColor);
      font-size: var(--sapFontSmallSize);
      font-weight: 700;
      color: var(--sapList_HeaderTextColor);
      flex-shrink: 0;
    }
    .ext-list-body {
      overflow-y: auto;
      max-height: 720px;
    }
    .ext-list--hidden {
      display: none;
    }
    .ext-list-empty {
      padding: 2rem;
      text-align: center;
      color: var(--sapContent_LabelColor);
    }
    .ext-list-col { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
    .ext-list-col--thumb   { flex: 0 0 40px; }
    .ext-list-col--name    { flex: 0 0 160px; }
    .ext-list-col--desc    { flex: 1; }
    .ext-list-col--version { flex: 0 0 120px; text-align: center; }
    .ext-list-col--actions { flex: 0 0 160px; }
    .ext-list-col--status  { flex: 0 0 160px; }
  `],
})
export class ExtensionListComponent implements OnChanges {
  @Input() extensions: Extension[] = [];
  @Input() repoCode = '';
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  private readonly logger = createLogger('ExtensionList');

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['extensions']) {
      const exts: Extension[] = changes['extensions'].currentValue ?? [];
      this.logger.debug('Extensions changed:', exts.length, 'items for repo:', this.repoCode);
    }
  }

  handleAction(event: CustomEvent): void {
    this.action.emit(event);
  }
}
