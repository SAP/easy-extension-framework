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
import { TranslatePipe } from '../../i18n';
import { getCSRFHeaders, getContextPath, handleApiError } from '../../utils';

@Component({
  selector: 'app-extension-detail',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-detail.component.html',
  styles: [`
    .ext-detail-body {
      display: flex;
      gap: 1.5rem;
      padding: 0.5rem 0;
    }
    .ext-detail-thumbnail { flex-shrink: 0; }
    @media (max-width: 599px) {
      .ext-detail-thumbnail { display: none; }
      .ext-detail-body { flex-direction: column; }
    }
    .ext-detail-content { flex: 1; display: flex; flex-direction: column; gap: 0.75rem; }
    .ext-detail-row { display: flex; gap: 0.5rem; align-items: baseline; }
    .ext-detail-label {
      font-weight: 600;
      font-size: var(--sapFontSmallSize);
      color: var(--sapContent_LabelColor);
      min-width: 120px;
      flex-shrink: 0;
    }
    .ext-detail-value { font-size: var(--sapFontSize); color: var(--sapTextColor); }
    .ext-detail-tags { display: flex; flex-wrap: wrap; gap: 0.25rem; }
    .ext-detail-actions { display: flex; gap: 0.5rem; margin-top: 0.5rem; }
    .ext-detail-progress {
      width: 100%;
      margin-top: 0.25rem;
    }
  `],
})
export class ExtensionDetailComponent implements OnChanges, OnDestroy {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() busy = false;
  @Input() open = false;

  @Output() readonly close = new EventEmitter<void>();
  @Output() readonly action = new EventEmitter<CustomEvent>();

  /** Live copy kept in sync with the store while dialog is open */
  liveExtension: Extension = {} as Extension;

  /** Available release versions for a system repository (populated when the extension is a system extension) */
  releases: string[] = [];
  selectedRelease = '';
  loadingReleases = false;

  private readonly display = inject(ExtensionDisplayService);
  private readonly actions = inject(ExtensionActionService);
  private readonly repositoryService = inject(RepositoryService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly poller = inject(RunningEventPollerService);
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
  get installedVersion(): string { return this.display.installedVersionLabel(this.liveExtension); }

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

  private async loadReleases(): Promise<void> {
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
