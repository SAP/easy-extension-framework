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
import { Injectable } from '@angular/core';
import { BaseService } from '../common';
import { InstallerEventType } from './installer-event.type';

/**
 * Angular service for managing Easy Installer operations.
 */
@Injectable({ providedIn: 'root' })
export class EasyInstallerService extends BaseService {
  /**
   * Get the installer process URL
   * @param context - The application context path
   * @returns The installer URL
   */
  private getUrl(context: string): string {
    return `${context}/easyhac/installer/process`;
  }

  /**
   * Create installer request payload
   */
  private createRequest(eventType: string, repository: string, extension?: string, configuration?: Record<string, unknown>, release?: string): string {
    const payload: Record<string, unknown> = { eventType, repository };
    if (extension) payload['extension'] = extension;
    if (configuration) payload['configuration'] = configuration;
    if (release) payload['release'] = release;
    if (eventType === InstallerEventType.UPDATE_REPOSITORY) payload['async'] = false;
    return JSON.stringify(payload);
  }

  /**
   * Update a repository from remote
   */
  updateRepository(repository: string, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.UPDATE_REPOSITORY, repository);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Update a (system) repository to a specific release, then upgrade its extensions from that release.
   */
  updateRepositoryToRelease(repository: string, release: string | undefined, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.UPDATE_REPOSITORY, repository, undefined, undefined, release);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Change a system repository extension to a specific release (upgrade or downgrade).
   * Checks out the repository to the given release, then reinstalls the extension from it.
   */
  async changeExtensionRelease(repository: string, extension: string, release: string, context: string, headers: Headers): Promise<any> {
    await this.updateRepositoryToRelease(repository, release, context, headers);
    return this.reinstallExtension(repository, extension, context, headers);
  }

  /**
   * Install an extension
   */
  installExtension(repository: string, extension: string, configuration: Record<string, unknown> | undefined, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.INSTALL_EXTENSION, repository, extension, configuration);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Reinstall/reload an extension
   */
  reinstallExtension(repository: string, extension: string, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.RELOAD_EXTENSION, repository, extension);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Uninstall an extension
   */
  uninstallExtension(repository: string, extension: string, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.UNINSTALL_EXTENSION, repository, extension);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Install, reload or uninstall all extensions of a repository, in the order of their dependencies.
   * An installation can leave some of them out.
   */
  processRepository(eventType: string, repository: string, context: string, headers: Headers, excludedExtensions: string[] = []) {
    const payload = { eventType, repository, ...(excludedExtensions.length ? { excludedExtensions } : {}) };
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, JSON.stringify(payload));
  }
}
