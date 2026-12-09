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
import { ExtensionDetailComponent } from '../extension-detail/extension-detail.component';

@Component({
  selector: 'app-extension-card',
  standalone: true,
  imports: [TranslatePipe, ExtensionDetailComponent],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-card.component.html',
  styles: [`
    .ext-tile {
      position: relative;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: flex-start;
      width: 100%;
      max-width: 165px;
      box-sizing: border-box;
      padding: 21px 10px 21px;
      border-radius: 16px;
      background: var(--sapTile_Background, var(--sapBaseColor));
      border: 1.5px solid var(--sapTile_BorderColor, transparent);
      box-shadow: var(--sapContent_Shadow0);
      cursor: default;
      transition: box-shadow 0.15s ease, transform 0.15s ease;
      user-select: none;
    }
    @media (max-width: 599px) {
      .ext-tile { max-width: 100%; }
    }
    .ext-tile:hover {
      box-shadow: var(--sapContent_Shadow2);
      transform: translateY(-2px);
    }
    .ext-tile--installed      { border-color: var(--sapPositiveColor); }
    .ext-tile--event-success  { border-color: var(--sapPositiveColor); }
    .ext-tile--event-failed   { border-color: var(--sapNegativeColor); }
    .ext-tile--event-warning  { border-color: var(--sapCriticalColor); }
    .ext-tile--event-running  { border-color: var(--sapInformativeColor); }
    /* avatar */
    .ext-tile-icon {
      margin-bottom: 8px;
      border-radius: 12px;
      overflow: hidden;
      box-shadow: var(--sapContent_Shadow1);
      width: 72px;
      height: 72px;
      flex-shrink: 0;
    }
    .ext-tile-icon img {
      width: 72px;
      height: 72px;
      object-fit: contain;
      display: block;
      background: var(--sapTile_Background, #fff);
    }
    /* name — always exactly 2 lines tall */
    .ext-tile-name {
      font-size: 10px;
      font-weight: 600;
      text-align: center;
      color: var(--sapTextColor);
      line-height: 1.3;
      max-width: 90%;
      overflow: hidden;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      height: 26px;
      flex-shrink: 0;
    }
    .ext-tile-version {
      font-size: 9px;
      color: var(--sapContent_LabelColor);
      margin-top: 2px;
      text-align: center;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      max-width: 90%;
    }
    /* progress bar — always rendered to reserve height */
    .ext-tile-progress { width: 100%; margin-top: 8px; flex-shrink: 0; }
    .ext-tile-progress--hidden { visibility: hidden; }
    /* shared corner badge */
    .ext-tile-badge {
      position: absolute;
      font-size: 14px;
      width: 14px;
      height: 14px;
      display: block;
      z-index: 2;
      pointer-events: none;
    }
    .ext-tile-badge--topleft    { top: 8px;    left: 9px;  }
    .ext-tile-badge--bottomleft { bottom: 8px; left: 9px;  }
    .ext-tile-badge--bottomright{ bottom: 8px; right: 9px; }
    .ext-tile-badge--warning    { color: var(--sapCriticalColor); }
    .ext-tile-badge--installed  { color: var(--sapPositiveColor); }
    .ext-tile-badge--event-success { color: var(--sapPositiveColor); }
    .ext-tile-badge--event-failed  { color: var(--sapNegativeColor); }
    .ext-tile-badge--event-warning { color: var(--sapCriticalColor); }
    .ext-tile-badge--event-running { color: var(--sapInformativeColor); }
  `],
})
export class ExtensionCardComponent implements OnInit, OnChanges, OnDestroy {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  showDetail = false;

  /**
   * liveExtension is the @Input() extension by default.
   * The poller may override it with a more recent snapshot while RUNNING.
   * When a fresh extension input arrives (after getExtensions()), it resets.
   */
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
      // Fresh data from parent (after getExtensions()) — always reset liveExtension
      this.liveExtension = { ...this.extension };
      // Start polling if now RUNNING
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
