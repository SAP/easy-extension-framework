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
import { DatePipe } from '@angular/common';
import { AccessService, RepositoryService, EasyInstallerService } from '../../services';
import { ExtensionStoreService } from '../../stores';
import { getCSRFHeaders, getContextPath, getErrorMessage, handleApiError, notifyResponse, createLogger } from '../../utils';
import { Repository, InstallerResponse } from '../../models';
import { RepositoryComponent } from '../repository/repository.component';
import { EasyInstallWizardComponent } from '../easy-install-wizard/easy-install-wizard.component';
import { EasyEventDetailsComponent } from '../easy-event-details/easy-event-details.component';
import { ExtensionQuestionDialogComponent } from '../extension-question-dialog/extension-question-dialog.component';
import { MessagesComponent } from '../messages/messages.component';
import { TranslatePipe } from '../../i18n';

@Component({
  selector: 'app-repositories',
  standalone: true,
  imports: [DatePipe, MessagesComponent, ExtensionQuestionDialogComponent, RepositoryComponent, EasyInstallWizardComponent, EasyEventDetailsComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repositories.component.html',
})
export class RepositoriesComponent implements OnInit {
  repoList: Repository[] = [];
  busy = false;
  loading = true;
  /** Why the repositories could not be read the last time */
  loadError = '';
  loadedAt: Date | null = null;

  private readonly repositoryService = inject(RepositoryService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly access = inject(AccessService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly logger = createLogger('Repositories');

  ngOnInit(): void {
    this.getRepositories();
  }

  async getRepositories(): Promise<void> {
    this.logger.debug('Retrieving all configured repositories...');
    this.loading = true;
    this.cdr.detectChanges();
    try {
      this.repoList = await this.repositoryService.getRepositories(getContextPath(), getCSRFHeaders());
      this.access.readOnly = this.repoList.some((repo) => repo.readOnly);
      this.syncExtensionsFromRepositories();
      this.loadedAt = new Date();
      this.loadError = '';
      this.logger.debug('Retrieved configured repositories.', this.repoList);
    } catch (error: any) {
      this.logger.error('Failed to retrieve repositories', error);
      this.loadError = getErrorMessage(error, 'Failed to retrieve repositories');
    } finally {
      this.loading = false;
      this.cdr.detectChanges();
    }
  }

  private syncExtensionsFromRepositories(): void {
    for (const repo of this.repoList) {
      this.extensionStore.setExtensions(repo.extensions ?? [], repo.code);
    }
  }

  async updateRepository(repo: Repository): Promise<void> {
    this.logger.debug(`Updating repository '${repo.code}' from the remote...`);
    this.busy = true;
    this.cdr.detectChanges();
    try {
      const response = await this.easyInstallerService.updateRepository(
        repo.code,
        getContextPath(),
        getCSRFHeaders()
      ) as InstallerResponse;
      notifyResponse(response, `update:${repo.code}`);
      this.logger.debug(`Updated repository '${repo.code}' from the remote.`);
    } catch (error: any) {
      handleApiError(error, 'Repositories', 'Failed to update repository', `update:${repo.code}`);
    } finally {
      // Also after an error, because the repository then says that its last update has failed
      await this.getRepositories();
      this.busy = false;
      this.cdr.detectChanges();
    }
  }
}
