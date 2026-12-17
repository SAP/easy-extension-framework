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
  OnInit,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  ChangeDetectorRef,
  inject,
} from '@angular/core';
import { Subscription } from 'rxjs';
import { Extension } from '../../models';
import { ExtensionActionService, ExtensionDisplayService, RunningEventPollerService } from '../../services';
import { TranslatePipe } from '../../i18n';
import { createLogger } from '../../utils';
import { ExtensionDetailComponent } from '../extension-detail/extension-detail.component';

@Component({
  selector: 'app-extension-row',
  standalone: true,
  imports: [TranslatePipe, ExtensionDetailComponent],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-row.component.html',
  styleUrl: './extension-row.component.scss',
})
export class ExtensionRowComponent implements OnInit, OnChanges, OnDestroy {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() repoRelease = '';
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  liveExtension!: Extension;
  showDetail = false;

  private readonly logger = createLogger('ExtensionRow');
  private readonly display = inject(ExtensionDisplayService);
  private readonly actions = inject(ExtensionActionService);
  private readonly poller = inject(RunningEventPollerService);
  private readonly cdr = inject(ChangeDetectorRef);
  private pollerSub: Subscription | undefined;

  get installTooltip(): string { return this.display.installTooltip(this.liveExtension); }
  get installIcon(): string { return this.display.installIcon(this.liveExtension); }
  get installDesign(): string { return this.display.installDesign(this.liveExtension); }
  get installedVersionLabel(): string { return this.display.installedVersionLabel(this.liveExtension, this.repoRelease); }
  get progressStyle(): string { return this.display.progressStyle(this.liveExtension); }
  get eventButtonDesign(): string { return this.display.eventButtonDesign(this.liveExtension); }
  get isRunning(): boolean { return this.display.isRunning(this.liveExtension); }

  ngOnInit(): void {
    this.liveExtension = { ...this.extension };
    this.subscribeToPoller();
    if (this.liveExtension.lastEventStatus === 'RUNNING') {
      this.poller.startPolling(this.liveExtension.id, this.repoCode);
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['extension'] && this.extension) {
      this.liveExtension = { ...this.extension };
      if (this.extension.lastEventStatus === 'RUNNING') {
        this.poller.startPolling(this.extension.id, this.repoCode);
      }
    }
  }

  ngOnDestroy(): void {
    this.pollerSub?.unsubscribe();
    if (this.poller.pollingForId === this.liveExtension?.id) {
      this.poller.stopPolling();
    }
  }

  openDetail(): void { this.showDetail = true; }
  closeDetail(): void { this.showDetail = false; }

  handleInstallClick(): void { this.actions.install(this.liveExtension, this.repoCode, this.action); }
  handleReloadClick(): void { this.actions.reload(this.liveExtension, this.action); }
  handleUninstallClick(): void { this.actions.uninstall(this.liveExtension, this.action); }

  handleEventDetailsClick(): void {
    this.logger.debug('Dispatching event-details event', { extensionId: this.liveExtension.id, repoCode: this.repoCode });
    this.actions.openEventDetails(this.liveExtension, this.repoCode);
  }

  private subscribeToPoller(): void {
    const id = this.extension.id;
    const repoCode = this.repoCode;
    this.pollerSub = this.poller.extension$.subscribe(ext => {
      if (ext.id === id && ext.repoCode === repoCode) {
        this.liveExtension = { ...ext };
        this.cdr.markForCheck();
      }
    });
  }
}
