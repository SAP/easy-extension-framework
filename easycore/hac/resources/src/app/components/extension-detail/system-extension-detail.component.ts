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
import { MessagesComponent } from '../messages/messages.component';
import { TranslatePipe } from '../../i18n';
import { AbstractExtensionDetailComponent } from './abstract-extension-detail.component';
import { getCSRFHeaders, getContextPath, handleApiError } from '../../utils';
import { RepositoryService } from '../../services';

@Component({
  selector: 'app-system-extension-detail',
  standalone: true,
  imports: [MessagesComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './system-extension-detail.component.html',
  styleUrl: './extension-detail.component.scss',
})
export class SystemExtensionDetailComponent extends AbstractExtensionDetailComponent {
  releases: string[] = [];
  selectedRelease = '';
  loadingReleases = false;

  private readonly repositoryService = inject(RepositoryService);

  get installedVersion(): string {
    return this.display.installedVersionLabel(this.liveExtension);
  }

  get releaseAction(): 'upgrade' | 'downgrade' | null {
    // The repository can have another release than the one that is installed
    const installedRelease = this.liveExtension.revision?.installed;
    if (!this.selectedRelease || !installedRelease) return null;
    if (this.selectedRelease === installedRelease) return null;
    const selectedIdx = this.releases.indexOf(this.selectedRelease);
    const currentIdx = this.releases.indexOf(installedRelease);
    if (selectedIdx === -1) return null;
    // Installed from an unknown release: only a new installation brings the available code
    if (currentIdx === -1) return this.liveExtension.installationNeeded ? 'upgrade' : null;
    // releases[0] is newest; lower index = newer = upgrade
    return selectedIdx < currentIdx ? 'upgrade' : 'downgrade';
  }

  protected override onOpen(): void {
    this.loadReleases();
  }

  async loadReleases(): Promise<void> {
    this.loadingReleases = true;
    try {
      const releases = await this.repositoryService.getReleases(this.repoCode, getContextPath(), getCSRFHeaders());
      this.releases = Array.isArray(releases) ? (releases as string[]) : [];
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
    if (!this.selectedRelease) return;
    if (this.releaseAction === 'downgrade') {
      this.actions.downgradeToRelease(this.liveExtension, this.selectedRelease, this.repoCode, this.action);
    } else {
      this.actions.updateToRelease(this.liveExtension, this.selectedRelease, this.action);
    }
  }

  /** Installs the selected release. The repository only has to be updated if it has another one. */
  handleInstallClick(): void {
    if (this.selectedRelease && this.selectedRelease !== this.liveExtension.revision?.available) {
      this.actions.updateToRelease(this.liveExtension, this.selectedRelease, this.action);
    } else {
      this.actions.install(this.liveExtension, this.repoCode, this.action);
    }
  }

  handleReinstallClick(): void {
    this.actions.reload(this.liveExtension, this.repoCode);
  }
}
