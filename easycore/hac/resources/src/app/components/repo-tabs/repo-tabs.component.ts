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
  OnInit,
  ChangeDetectorRef,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { RepositoryService, EasyInstallerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { getCSRFHeaders, getContextPath, handleApiError, notifyResponse, createLogger } from '../../utils';
import { RepoExtComponent } from '../repo-ext/repo-ext.component';
import { EasyInstallWizardComponent } from '../easy-install-wizard/easy-install-wizard.component';
import { EasyEventDetailsComponent } from '../easy-event-details/easy-event-details.component';
import { TranslatePipe } from '../../i18n';

/**
 * Repository tabs component. Registered as the <repo-tabs> custom element.
 * Equivalent of RepoTabs.svelte.
 */
@Component({
  selector: 'app-repo-tabs',
  standalone: true,
  imports: [RepoExtComponent, EasyInstallWizardComponent, EasyEventDetailsComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repo-tabs.component.html',
})
export class RepoTabsComponent implements OnInit {
  repoList: any[] = [];
  busy = false;

  private readonly repositoryService = inject(RepositoryService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly logger = createLogger('RepoTabs');

  ngOnInit(): void {
    this.getRepositories();
  }

  private getRepositoryCodeFromEvent(event: Event): string | null {
    const current = event.currentTarget as HTMLElement | null;
    const target = event.target as HTMLElement | null;

    return (
      current?.getAttribute('repo-code') ??
      target?.getAttribute('repo-code') ??
      target?.closest('[repo-code]')?.getAttribute('repo-code') ??
      null
    );
  }

  async getRepositories(): Promise<void> {
    this.logger.debug('Retrieving all configured repositories...');
    try {
      this.repoList = await this.repositoryService.getRepositories(getContextPath(), getCSRFHeaders());
      this.syncExtensionsFromRepositories();
      this.logger.debug('Retrieved configured repositories.', this.repoList);
    } catch (error: any) {
      handleApiError(error, 'RepoTabs', 'Failed to retrieve repositories');
    } finally {
      this.cdr.detectChanges();
    }
  }

  private syncExtensionsFromRepositories(): void {
    for (const repo of this.repoList) {
      this.extensionStore.setExtensions(repo.extensions ?? [], repo.code);
    }
  }

  async buttonClick(event: Event): Promise<void> {
    const repositoryCode = this.getRepositoryCodeFromEvent(event);
    if (!repositoryCode) return;

    this.logger.debug(`Updating repository '${repositoryCode}' from the remote...`);

    this.busy = true;
    this.cdr.detectChanges();
    try {
      const response: any = await this.easyInstallerService.updateRepository(
        repositoryCode,
        getContextPath(),
        getCSRFHeaders()
      );
      notifyResponse(response);
      this.logger.debug(`Updated repository '${repositoryCode}' from the remote.`);
      await this.getRepositories();
    } catch (error: any) {
      handleApiError(error, 'RepoTabs', 'Failed to update repository');
    } finally {
      this.busy = false;
      this.cdr.detectChanges();
    }
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter') {
      void this.buttonClick(event).catch((error: any) => {
        handleApiError(error, 'RepoTabs', 'Failed to update repository');
      });
    }
  }
}
