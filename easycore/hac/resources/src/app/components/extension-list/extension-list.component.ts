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
  OnInit,
  OnDestroy,
  SimpleChanges,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  ElementRef,
  inject,
} from '@angular/core';
import { Extension } from '../../models';
import { ExtensionRowComponent } from '../extension-row/extension-row.component';
import { TranslatePipe } from '../../i18n';
import { createLogger } from '../../utils';

const MIN_PAGE_SIZE = 5;
const HEADER_HEIGHT = 44;
const PAGINATION_HEIGHT = 40;
const ROW_HEIGHT = 52;

@Component({
  selector: 'app-extension-list',
  standalone: true,
  imports: [ExtensionRowComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-list.component.html',
  styleUrl: './extension-list.component.scss',
})
export class ExtensionListComponent implements OnChanges, OnInit, OnDestroy {
  @Input() extensions: Extension[] = [];
  @Input() repoCode = '';
  @Input() repoSystem = false;
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  private readonly logger = createLogger('ExtensionList');
  private readonly el = inject(ElementRef);
  private ro: ResizeObserver | null = null;

  pageSize = MIN_PAGE_SIZE;
  currentPage = 0;

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.extensions.length / this.pageSize));
  }

  get repoLocal(): boolean {
    return this.extensions.length > 0 && (this.extensions[0].localRepo ?? false);
  }

  get pagedExtensions(): Extension[] {
    const start = this.currentPage * this.pageSize;
    return this.extensions.slice(start, start + this.pageSize);
  }

  ngOnInit(): void {
    this.ro = new ResizeObserver((entries) => {
      const entry = entries[0];
      const height = entry.contentRect?.height ?? this.el.nativeElement.offsetHeight;
      const newPageSize = Math.max(MIN_PAGE_SIZE, Math.floor((height - HEADER_HEIGHT - PAGINATION_HEIGHT) / ROW_HEIGHT));
      if (newPageSize !== this.pageSize) {
        this.pageSize = newPageSize;
        this.currentPage = 0;
      }
    });
    this.ro.observe(this.el.nativeElement);
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['extensions']) {
      const exts: Extension[] = changes['extensions'].currentValue ?? [];
      this.logger.debug('Extensions changed:', exts.length, 'items for repo:', this.repoCode);
      this.currentPage = 0;
    }
  }

  ngOnDestroy(): void {
    this.ro?.disconnect();
    this.ro = null;
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages) return;
    this.currentPage = page;
  }

  handleAction(event: CustomEvent): void {
    this.action.emit(event);
  }
}
