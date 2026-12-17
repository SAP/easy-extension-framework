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
  Input,
  Output,
  EventEmitter,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  ChangeDetectorRef,
  inject,
  Directive,
} from '@angular/core';
import { Subscription } from 'rxjs';
import { Extension } from '../../models';
import { ExtensionActionService, ExtensionDisplayService, RunningEventPollerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { TranslationService } from '../../i18n/translation.service';

@Directive()
export abstract class AbstractExtensionDetailComponent implements OnChanges, OnDestroy {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() busy = false;
  @Input() open = false;

  @Output() readonly close = new EventEmitter<void>();
  @Output() readonly action = new EventEmitter<CustomEvent>();

  liveExtension: Extension = {} as Extension;
  activeTooltip = '';

  protected readonly display = inject(ExtensionDisplayService);
  protected readonly actions = inject(ExtensionActionService);
  protected readonly extensionStore = inject(ExtensionStoreService);
  protected readonly poller = inject(RunningEventPollerService);
  protected readonly translationService = inject(TranslationService);
  protected readonly cdr = inject(ChangeDetectorRef);

  private storeSub: Subscription | undefined;
  private pollerSub: Subscription | undefined;

  get isRunning(): boolean { return this.liveExtension?.lastEventStatus === 'RUNNING'; }
  get progressStyle(): string { return this.display.progressStyle(this.liveExtension); }
  get eventButtonDesign(): string { return this.display.eventButtonDesign(this.liveExtension); }
  get installTooltip(): string { return this.display.installTooltip(this.liveExtension); }
  get installIcon(): string { return this.display.installIcon(this.liveExtension); }
  get installDesign(): string { return this.display.installDesign(this.liveExtension); }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['extension'] && this.extension) {
      this.liveExtension = { ...this.extension };
    }
    if (changes['open']) {
      if (this.open) {
        this.liveExtension = { ...this.extension };
        this.subscribeToPoller();
        this.subscribeToStore();
        this.onOpen();
        if (this.isRunning) {
          this.poller.startPolling(this.liveExtension.id, this.repoCode);
        }
      } else {
        this.unsubscribe();
      }
    }
  }

  ngOnDestroy(): void {
    this.unsubscribe();
  }

  /** Hook for subclasses to perform extra work when the dialog opens (e.g. load releases). */
  protected onOpen(): void {}

  handleClose(): void {
    this.unsubscribe();
    this.close.emit();
  }

  handleReloadClick(): void {
    this.actions.reload(this.liveExtension, this.action);
  }

  handleUninstallClick(): void {
    this.actions.uninstall(this.liveExtension, this.action);
  }

  handleEventDetailsClick(): void {
    this.actions.openEventDetails(this.liveExtension, this.repoCode);
  }

  showFieldTooltip(event: MouseEvent, key: string): void {
    this.activeTooltip = this.translationService.translate(key);
    this.cdr.detectChanges();
    const popover = document.getElementById('ext-detail-info-popover') as any;
    if (popover) {
      popover.opener = event.currentTarget as HTMLElement;
      popover.open = true;
    }
  }

  private subscribeToStore(): void {
    this.storeSub = this.extensionStore.extensions$.subscribe(exts => {
      const updated = exts.find(e => e.id === this.extension.id && e.repoCode === this.repoCode);
      if (updated) {
        this.liveExtension = { ...updated };
        if (updated.lastEventStatus === 'RUNNING') {
          this.poller.startPolling(updated.id, this.repoCode);
        }
        this.cdr.markForCheck();
      }
    });
  }

  private subscribeToPoller(): void {
    this.pollerSub = this.poller.extension$.subscribe(ext => {
      if (ext.id === this.extension.id) {
        this.liveExtension = { ...ext };
        this.cdr.markForCheck();
      }
    });
  }

  private unsubscribe(): void {
    this.storeSub?.unsubscribe();
    this.storeSub = undefined;
    this.pollerSub?.unsubscribe();
    this.pollerSub = undefined;
  }
}
