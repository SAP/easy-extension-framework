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

import { EventEmitter, Injectable, inject } from '@angular/core';
import { EasyEventService } from './event';
import { EasyInstallerService, InstallerEventType } from './installer';
import { ExtensionActionService } from './extension-action.service';
import { RunningEventPollerService } from './running-event-poller.service';
import { ExtensionStoreService } from '../stores';
import { createLogger, getCSRFHeaders, getContextPath, handleApiError, notifyResponse } from '../utils';

const UPDATE_POLL_INTERVAL_MS = 1_000;
const logger = createLogger('ExtensionProcess');

/** An action that a details dialog asks for */
export interface ExtensionAction {
  extensionId: string;
  eventType: string;
  configuration?: any;
  release?: string;
}

/** Starts the actions of the details, for each page that shows them */
@Injectable({ providedIn: 'root' })
export class ExtensionProcessService {
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly easyEventService = inject(EasyEventService);
  private readonly extensionActions = inject(ExtensionActionService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly poller = inject(RunningEventPollerService);

  /**
   * Sends the action, tells the user the answer and reads the extensions again.
   * @param refresh reads the extensions of the repository again
   */
  async perform(repoCode: string, action: ExtensionAction, refresh: () => Promise<void>): Promise<void> {
    const messageKey = `${repoCode}:${action.extensionId}`;
    try {
      notifyResponse(await this.send(repoCode, action, refresh), messageKey);
      logger.debug(`Started ${action.eventType} for '${messageKey}'`);
    } catch (error: any) {
      handleApiError(error, `RepoExt ${repoCode}`, 'Failed to perform action', messageKey);
    } finally {
      // An older answer of the poller must not take the place of this one
      this.poller.stopPolling();
      await refresh();
    }
  }

  private async send(repoCode: string, { extensionId, eventType, configuration, release }: ExtensionAction, refresh: () => Promise<void>): Promise<any> {
    switch (eventType) {
      case InstallerEventType.UPDATE_REPOSITORY:
        return this.changeRelease(repoCode, extensionId, release!, refresh);
      case InstallerEventType.INSTALL_EXTENSION:
        return this.easyInstallerService.installExtension(repoCode, extensionId, configuration, getContextPath(), getCSRFHeaders());
      case InstallerEventType.RELOAD_EXTENSION:
        return this.easyInstallerService.reinstallExtension(repoCode, extensionId, getContextPath(), getCSRFHeaders());
      case InstallerEventType.UNINSTALL_EXTENSION:
        return this.easyInstallerService.uninstallExtension(repoCode, extensionId, getContextPath(), getCSRFHeaders());
      default:
        return Promise.reject({ message: 'Unknown event type' });
    }
  }

  /** Updates the repository to the release and installs the extension from it. A reload would keep the code that is installed. */
  private async changeRelease(repoCode: string, extensionId: string, release: string, refresh: () => Promise<void>): Promise<any> {
    const update: any = await this.easyInstallerService.updateRepositoryToRelease(repoCode, release, getContextPath(), getCSRFHeaders());
    await this.waitForUpdate(update.eventId);
    await refresh();
    const extension = this.extensionStore.extensions.find((ext) => ext.repoCode === repoCode && ext.id === extensionId);
    if (extension?.configurationSchema) {
      // The release can have new settings, so the wizard asks for them and starts the installation
      this.extensionActions.install(extension, repoCode, new EventEmitter<CustomEvent>());
      return update;
    }
    return this.easyInstallerService.installExtension(repoCode, extensionId, undefined, getContextPath(), getCSRFHeaders());
  }

  /** The other nodes of a cluster update later than the one that answers. Until then the server refuses an installation. */
  private async waitForUpdate(eventId: string): Promise<void> {
    let status = 'RUNNING';
    while (status === 'RUNNING') {
      try {
        status = (await this.easyEventService.getEvent(eventId, getContextPath(), getCSRFHeaders()) as any).status;
      } catch (error: any) {
        // The server can be busy, the next try shows the state
        logger.debug(`Failed to read event '${eventId}'`, error);
      }
      if (status === 'RUNNING') {
        await new Promise((resolve) => setTimeout(resolve, UPDATE_POLL_INTERVAL_MS));
      }
    }
    if (status !== 'SUCCESS') {
      throw new Error(`The repository could not be updated, so the extension was not changed. EventId: ${eventId}`);
    }
  }
}
