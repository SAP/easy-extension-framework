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
import { AccessService, EasyEventService, ExtensionActionService, ExtensionDisplayService, RunningEventPollerService, ScreenService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { TranslationService } from '../../i18n/translation.service';
import { DESIGN_BY_STATUS } from '../../ui';
import { getCSRFHeaders, getContextPath } from '../../utils';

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
  nodeStatusEntries: { nodeName: string; status: string; design: string }[] = [];

  readonly designByStatus = DESIGN_BY_STATUS;

  protected readonly access = inject(AccessService);
  protected readonly screen = inject(ScreenService);
  protected readonly display = inject(ExtensionDisplayService);
  protected readonly actions = inject(ExtensionActionService);
  protected readonly extensionStore = inject(ExtensionStoreService);
  protected readonly poller = inject(RunningEventPollerService);
  protected readonly translationService = inject(TranslationService);
  protected readonly cdr = inject(ChangeDetectorRef);
  protected readonly easyEventService = inject(EasyEventService);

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
        this.loadNodeStatus();
        if (this.isRunning) {
          this.poller.startPolling(this.liveExtension.id, this.repoCode);
        }
      } else {
        this.unsubscribe();
        this.nodeStatusEntries = [];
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
    this.actions.reload(this.liveExtension, this.repoCode);
  }

  handleUninstallClick(): void {
    this.actions.uninstall(this.liveExtension, this.repoCode);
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

  private async loadNodeStatus(): Promise<void> {
    if (!this.liveExtension.id || !this.repoCode) {
      return;
    }
    try {
      const nodes: any[] = await this.easyEventService.getNodeStatusForExtension(
        this.repoCode,
        this.liveExtension.id,
        getContextPath(),
        getCSRFHeaders()
      );
      if (!Array.isArray(nodes) || nodes.length === 0) {
        return;
      }
      this.nodeStatusEntries = nodes.map(node => ({
        nodeName: node.nodeName,
        status: node.status,
        design: (this.designByStatus as any)[node.status] ?? 'Default',
      }));
      this.cdr.markForCheck();
    } catch {
      // non-critical — node status is a best-effort indicator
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
      if (ext.id === this.extension.id && ext.repoCode === this.repoCode) {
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
