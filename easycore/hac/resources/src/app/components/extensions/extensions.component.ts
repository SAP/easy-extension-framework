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

import { ChangeDetectorRef, Component, CUSTOM_ELEMENTS_SCHEMA, Input, OnDestroy, OnInit, ViewEncapsulation, inject } from '@angular/core';
import { Subscription, combineLatest } from 'rxjs';
import { AppEvent } from '../../constants';
import { TranslatePipe } from '../../i18n';
import { Extension, Repository } from '../../models';
import { EasyExtensionService, ExtensionProcessService, PageAddressService, RunningEventPollerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { ViewMode, getCSRFHeaders, getContextPath, handleApiError, keepViewMode, matchesSearch, readViewMode } from '../../utils';
import { ExtensionDetailsComponent } from '../extension-details/extension-details.component';
import { ExtensionGridComponent } from '../extension-grid/extension-grid.component';
import { ExtensionListComponent } from '../extension-list/extension-list.component';

/** The extensions of all repositories, or of the one that the address names */
@Component({
  selector: 'app-extensions',
  standalone: true,
  imports: [ExtensionListComponent, ExtensionGridComponent, ExtensionDetailsComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extensions.component.html',
  // The same toolbar as above the extensions of one repository
  styleUrl: '../repository/repository.component.scss',
})
export class ExtensionsComponent implements OnInit, OnDestroy {
  repositories: Repository[] = [];
  /** By their codes. Without them if there is only one repository */
  repositoryNames: Record<string, string> = {};

  @Input({ alias: 'repositories' }) set knownRepositories(repositories: Repository[]) {
    this.repositories = repositories;
    this.repositoryNames = repositories.length > 1 ? Object.fromEntries(repositories.map(({ code, name }) => [code, name || code])) : {};
  }

  protected readonly address = inject(PageAddressService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly extensionService = inject(EasyExtensionService);
  private readonly process = inject(ExtensionProcessService);
  private readonly poller = inject(RunningEventPollerService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly subscriptions = new Subscription();
  private readonly refreshHandler = this.handleRefreshExtension.bind(this);

  repository = '';
  search = '';
  /** Those that match the repository and the search */
  extensions: Extension[] = [];
  chosen: Extension | null = null;
  hasExtensions = false;
  busy = false;
  viewMode = readViewMode();

  ngOnInit(): void {
    this.subscriptions.add(
      combineLatest([this.extensionStore.extensions$, this.address.state$]).subscribe(([all, { repository, search, extension }]) => {
        this.repository = repository;
        this.search = search;
        this.hasExtensions = all.length > 0;
        this.extensions = all.filter((ext) => (!repository || ext.repoCode === repository) && matchesSearch(ext, search));
        this.chosen = all.find(({ id, repoCode }) => id === extension?.id && repoCode === extension.repository) ?? null;
        this.cdr.markForCheck();
      })
    );
    this.subscriptions.add(
      this.extensionStore.globalEventRunning$.subscribe((running) => {
        this.busy = running;
        this.cdr.markForCheck();
      })
    );
    document.addEventListener(AppEvent.EXTENSION_REFRESH, this.refreshHandler);
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
    document.removeEventListener(AppEvent.EXTENSION_REFRESH, this.refreshHandler);
  }

  chooseRepository(event: Event): void {
    this.address.change({ repository: (event.target as HTMLSelectElement).value });
  }

  searchFor(event: Event): void {
    this.address.change({ search: (event.target as HTMLInputElement).value });
  }

  show(mode: ViewMode): void {
    this.viewMode = mode;
    keepViewMode(mode);
  }

  async performAction(event: CustomEvent): Promise<void> {
    const repoCode = this.chosen?.repoCode;
    if (!repoCode) return;
    this.busy = true;
    this.cdr.detectChanges();
    await this.process.perform(repoCode, event.detail, () => this.refresh(repoCode));
    this.busy = this.extensionStore.isAnyEventRunning;
    this.cdr.detectChanges();
  }

  private async refresh(repoCode: string): Promise<void> {
    try {
      const extensions = await this.extensionService.getExtensionsForRepository(repoCode, getContextPath(), getCSRFHeaders()) as Extension[];
      this.extensionStore.setExtensions(extensions, repoCode);
    } catch (error: any) {
      handleApiError(error, `Extensions ${repoCode}`, 'Failed to retrieve extensions', `refresh:${repoCode}`);
    }
    this.cdr.detectChanges();
  }

  /** A dialog has started an action for an extension */
  private async handleRefreshExtension(event: Event): Promise<void> {
    const repoCode = (event as CustomEvent).detail?.repoCode;
    if (!repoCode) return;
    // An older answer of the poller must not take the place of this one
    this.poller.stopPolling();
    await this.refresh(repoCode);
  }
}
