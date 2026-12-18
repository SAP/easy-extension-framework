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
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { TranslatePipe } from '../../i18n';
import { AbstractExtensionDetailComponent } from './abstract-extension-detail.component';
import { getCSRFHeaders, getContextPath, handleApiError } from '../../utils';
import { RepositoryService } from '../../services';
import { Repository } from '../../models';

@Component({
  selector: 'app-system-extension-detail',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './system-extension-detail.component.html',
  styleUrl: './extension-detail.component.scss',
})
export class SystemExtensionDetailComponent extends AbstractExtensionDetailComponent {
  currentRepoRelease = '';

  releases: string[] = [];
  selectedRelease = '';
  loadingReleases = false;

  private readonly repositoryService = inject(RepositoryService);

  get installedVersion(): string {
    return this.currentRepoRelease || this.display.installedVersionLabel(this.liveExtension);
  }

  get releaseAction(): 'upgrade' | 'downgrade' | null {
    if (!this.selectedRelease || !this.currentRepoRelease) return null;
    if (this.selectedRelease === this.currentRepoRelease) return null;
    const selectedIdx = this.releases.indexOf(this.selectedRelease);
    const currentIdx = this.releases.indexOf(this.currentRepoRelease);
    if (selectedIdx === -1 || currentIdx === -1) return null;
    // releases[0] is newest; lower index = newer = upgrade
    return selectedIdx < currentIdx ? 'upgrade' : 'downgrade';
  }

  protected override onOpen(): void {
    this.loadReleases();
  }

  async loadReleases(): Promise<void> {
    this.loadingReleases = true;
    try {
      const [releases, repos] = await Promise.all([
        this.repositoryService.getReleases(this.repoCode, getContextPath(), getCSRFHeaders()),
        this.repositoryService.getRepositories(getContextPath(), getCSRFHeaders()),
      ]);
      this.releases = Array.isArray(releases) ? (releases as string[]) : [];
      const repo = (Array.isArray(repos) ? repos as Repository[] : []).find(r => r.code === this.repoCode);
      this.currentRepoRelease = repo?.release ?? '';
      this.selectedRelease = this.releases[0] ?? '';
    } catch (error: any) {
      handleApiError(error, 'SystemExtensionDetail', 'Failed to retrieve releases');
      this.releases = [];
    } finally {
      this.loadingReleases = false;
      this.cdr.markForCheck();
    }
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

  handleReinstallClick(): void {
    this.actions.reload(this.liveExtension, this.action);
  }
}
