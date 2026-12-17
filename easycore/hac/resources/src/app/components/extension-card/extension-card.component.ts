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
import { DESIGN_BY_STATUS, PROGRESS_STYLE_BY_STATUS } from '../../ui';
import { TranslatePipe } from '../../i18n';
import { TranslationService } from '../../i18n/translation.service';
import { ExtensionDisplayService, RunningEventPollerService } from '../../services';
import { CoreExtensionDetailComponent } from '../extension-detail/core-extension-detail.component';
import { LocalExtensionDetailComponent } from '../extension-detail/local-extension-detail.component';
import { SystemExtensionDetailComponent } from '../extension-detail/system-extension-detail.component';

@Component({
  selector: 'app-extension-card',
  standalone: true,
  imports: [TranslatePipe, CoreExtensionDetailComponent, LocalExtensionDetailComponent, SystemExtensionDetailComponent],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-card.component.html',
  styleUrl: './extension-card.component.scss',
})
export class ExtensionCardComponent implements OnInit, OnChanges, OnDestroy {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() repoSystem = false;
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  showDetail = false;

  liveExtension!: Extension;

  private readonly translationService = inject(TranslationService);
  private readonly display = inject(ExtensionDisplayService);
  private readonly poller = inject(RunningEventPollerService);
  private readonly cdr = inject(ChangeDetectorRef);
  private pollerSub: Subscription | undefined;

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

  get isRunning(): boolean { return this.display.isRunning(this.liveExtension); }

  get eventStatusIcon(): string {
    const icons: Record<string, string> = {
      SUCCESS: 'accept', FAILED: 'error', WARNING: 'alert', RUNNING: 'synchronize',
    };
    return icons[this.liveExtension.lastEventStatus ?? ''] ?? 'hint';
  }

  get eventStatusTitle(): string {
    return this.translationService.translate('extensionCard.eventStatusTitle', {
      status: this.liveExtension.lastEventStatus ?? '',
    });
  }

  get installTooltip(): string { return this.display.installTooltip(this.liveExtension); }
  get installIcon(): string { return this.display.installIcon(this.liveExtension); }
  get progressStyle(): string { return this.display.progressStyle(this.liveExtension); }
  get installedVersionLabel(): string { return this.display.installedVersionLabel(this.liveExtension); }
}
