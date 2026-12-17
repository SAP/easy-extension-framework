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
  OnDestroy,
  SimpleChanges,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  ChangeDetectorRef,
  inject,
} from '@angular/core';
import { Subscription } from 'rxjs';
import { Extension } from '../../models';
import { ExtensionActionService, ExtensionDisplayService, RepositoryService, RunningEventPollerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { TranslatePipe, TranslationService } from '../../i18n';
import { getCSRFHeaders, getContextPath, handleApiError } from '../../utils';

@Component({
  selector: 'app-extension-detail',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-detail.component.html',
  styleUrl: './extension-detail.component.scss',
})
export class ExtensionDetailComponent implements OnChanges, OnDestroy {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() repoRelease = '';
  @Input() busy = false;
  @Input() open = false;

  @Output() readonly close = new EventEmitter<void>();
  @Output() readonly action = new EventEmitter<CustomEvent>();

  /** Live copy kept in sync with the store while dialog is open */
  liveExtension: Extension = {} as Extension;

  activeTooltip = '';

  /** Available release versions for a system repository (populated when the extension is a system extension) */
  releases: string[] = [];
  selectedRelease = '';
  loadingReleases = false;

  private readonly display = inject(ExtensionDisplayService);
  private readonly actions = inject(ExtensionActionService);
  private readonly repositoryService = inject(RepositoryService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly poller = inject(RunningEventPollerService);
  private readonly translationService = inject(TranslationService);
  private readonly cdr = inject(ChangeDetectorRef);
  private storeSub: Subscription | undefined;
  private pollerSub: Subscription | undefined;

  get isRunning(): boolean { return this.liveExtension?.lastEventStatus === 'RUNNING'; }
  get progressStyle(): string { return this.display.progressStyle(this.liveExtension); }
  get eventButtonDesign(): string { return this.display.eventButtonDesign(this.liveExtension); }
  get installTooltip(): string { return this.display.installTooltip(this.liveExtension); }
  get installIcon(): string { return this.display.installIcon(this.liveExtension); }
  get installDesign(): string { return this.display.installDesign(this.liveExtension); }
  get availableVersion(): string { return this.display.availableVersionLabel(this.liveExtension); }
  get installedVersion(): string { return this.display.installedVersionLabel(this.liveExtension, this.repoRelease); }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['extension'] && this.extension) {
      this.liveExtension = { ...this.extension };
    }
    if (changes['open']) {
      if (this.open) {
        this.liveExtension = { ...this.extension };
        this.subscribeToPoller();
        this.subscribeToStore();
        if (this.liveExtension.system) {
          this.loadReleases();
        }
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

  handleInstallClick(): void {
    this.actions.install(this.liveExtension, this.repoCode, this.action);
  }

  handleReloadClick(): void {
    this.actions.reload(this.liveExtension, this.action);
  }

  handleUninstallClick(): void {
    this.actions.uninstall(this.liveExtension, this.action);
  }

  handleReleaseChange(event: Event): void {
    const target = event.target as HTMLSelectElement & { selectedOption?: { value?: string } };
    this.selectedRelease = target?.selectedOption?.value ?? (target?.value ?? '');
  }

  handleUpdateToReleaseClick(): void {
    if (this.selectedRelease) {
      this.actions.updateToRelease(this.liveExtension, this.selectedRelease, this.action);
    }
  }

  async loadReleases(): Promise<void> {
    this.loadingReleases = true;
    try {
      const releases = await this.repositoryService.getReleases(this.repoCode, getContextPath(), getCSRFHeaders());
      this.releases = Array.isArray(releases) ? (releases as string[]) : [];
      this.selectedRelease = this.releases[0] ?? '';
    } catch (error: any) {
      handleApiError(error, 'ExtensionDetail', 'Failed to retrieve releases');
      this.releases = [];
    } finally {
      this.loadingReleases = false;
      this.cdr.markForCheck();
    }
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

  handleEventDetailsClick(): void {
    this.actions.openEventDetails(this.liveExtension, this.repoCode);
  }

  handleClose(): void {
    this.unsubscribe();
    this.close.emit();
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
