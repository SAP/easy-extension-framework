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

/**
 * Renders the full extension data table.
 * Equivalent of ExtensionTable.svelte.
 */
@Component({
  selector: 'app-extension-table',
  standalone: true,
  imports: [ExtensionRowComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-table.component.html',
  styles: [`
    .pagination-bar {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 0.5rem;
      padding: 0.5rem 0;
    }
    .pagination-info {
      font-size: 0.875rem;
      min-width: 3rem;
      text-align: center;
    }
  `],
})
export class ExtensionTableComponent implements OnChanges {
  @Input() extensions: Extension[] = [];
  @Input() repoCode = '';
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  readonly pageSize = 10;
  currentPage = 0;

  private readonly logger = createLogger('ExtensionTable');

  get totalPages(): number {
    return Math.ceil(this.extensions.length / this.pageSize);
  }

  get pagedExtensions(): Extension[] {
    const start = this.currentPage * this.pageSize;
    return this.extensions.slice(start, start + this.pageSize);
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['extensions']) {
      const exts: Extension[] = changes['extensions'].currentValue ?? [];
      this.logger.debug('Extensions changed:', exts.length, 'items for repo:', this.repoCode);
      this.currentPage = 0;
    }
  }

  goToPage(page: number): void {
    if (page >= 0 && page < this.totalPages) {
      this.currentPage = page;
    }
  }

  handleAction(event: CustomEvent): void {
    this.action.emit(event);
  }
}
