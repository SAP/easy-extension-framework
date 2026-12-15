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
import { Repository, InstallerResponse } from '../../models';
import { RepositoryComponent } from '../repository/repository.component';
import { EasyInstallWizardComponent } from '../easy-install-wizard/easy-install-wizard.component';
import { EasyEventDetailsComponent } from '../easy-event-details/easy-event-details.component';
import { TranslatePipe } from '../../i18n';

@Component({
  selector: 'app-repositories',
  standalone: true,
  imports: [RepositoryComponent, EasyInstallWizardComponent, EasyEventDetailsComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repositories.component.html',
})
export class RepositoriesComponent implements OnInit {
  repoList: Repository[] = [];
  busy = false;

  private readonly repositoryService = inject(RepositoryService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly logger = createLogger('Repositories');

  ngOnInit(): void {
    this.getRepositories();
  }

  async getRepositories(): Promise<void> {
    this.logger.debug('Retrieving all configured repositories...');
    try {
      this.repoList = await this.repositoryService.getRepositories(getContextPath(), getCSRFHeaders());
      this.syncExtensionsFromRepositories();
      this.logger.debug('Retrieved configured repositories.', this.repoList);
    } catch (error: any) {
      handleApiError(error, 'Repositories', 'Failed to retrieve repositories');
    } finally {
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
      notifyResponse(response);
      this.logger.debug(`Updated repository '${repo.code}' from the remote.`);
      await this.getRepositories();
    } catch (error: any) {
      handleApiError(error, 'Repositories', 'Failed to update repository');
    } finally {
      this.busy = false;
      this.cdr.detectChanges();
    }
  }
}
