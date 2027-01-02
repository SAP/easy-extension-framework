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
import { Injectable, EventEmitter, inject } from '@angular/core';
import { Extension } from '../models';
import { EasyExtensionService } from './extension';
import { InstallerEventType } from './installer';
import { AppEvent } from '../constants';
import { clearMessages, getContextPath, getCSRFHeaders, getErrorReasons, isConnectionError, notifyResponse } from '../utils';

/** What the user is asked before an action starts */
export interface ExtensionQuestion {
  extension: Extension;
  repoCode: string;
  eventType: string;
  release?: string;
  /** Starts the action instead of the dialog */
  confirmed?: () => void;
}

@Injectable({ providedIn: 'root' })
export class ExtensionActionService {
  private readonly easyExtensionService = inject(EasyExtensionService);

  install(extension: Extension, repoCode: string, action: EventEmitter<CustomEvent>): void {
    if (extension.configurationSchema) {
      document.dispatchEvent(
        new CustomEvent(AppEvent.INSTALL_WIZARD_OPEN, {
          detail: {
            extensionId: extension.id,
            extensions: [extension],
            repoCode,
            eventType: InstallerEventType.INSTALL_EXTENSION,
          },
        })
      );
    } else {
      action.emit(new CustomEvent('action', {
        detail: { extensionId: extension.id, eventType: InstallerEventType.INSTALL_EXTENSION },
      }));
    }
  }

  /** The dialog starts it, and only asks if other extensions are reloaded too. */
  reload(extension: Extension, repoCode: string): void {
    this.ask({ extension, repoCode, eventType: InstallerEventType.RELOAD_EXTENSION });
  }

  /** The dialog starts it when the user has confirmed it. */
  uninstall(extension: Extension, repoCode: string): void {
    this.ask({ extension, repoCode, eventType: InstallerEventType.UNINSTALL_EXTENSION });
  }

  /** Goes back to an older release when the user has confirmed it. */
  downgradeToRelease(extension: Extension, release: string, repoCode: string, action: EventEmitter<CustomEvent>): void {
    this.ask({
      extension,
      repoCode,
      eventType: InstallerEventType.UPDATE_REPOSITORY,
      release,
      confirmed: () => this.updateToRelease(extension, release, action),
    });
  }

  /**
   * Sends the request of a dialog that stays open until the action has started.
   * @returns the reasons why it has not started, or nothing if it has
   */
  async start(extensionId: string, repoCode: string, request: () => Promise<unknown>): Promise<string[]> {
    const key = `${repoCode}:${extensionId}`;
    try {
      notifyResponse(await request(), key);
    } catch (error: any) {
      console.error(`[ExtensionAction ${key}] Error:`, error);
      if (!isConnectionError(error)) return getErrorReasons(error, 'The action could not be started.');
      const running = await this.isRunning(extensionId, repoCode);
      if (running === undefined) return ['The connection was lost. The action may have started. Look at the extension before you try again.'];
      if (!running) return ['The connection was lost, and the extension is not being changed now. Look at its last event before you try again.'];
      clearMessages(key);
    }
    document.dispatchEvent(new CustomEvent(AppEvent.EXTENSION_REFRESH, { detail: { extensionId, repoCode } }));
    return [];
  }

  /** The answer of a request was lost, so the state of the extension tells if it has arrived */
  private async isRunning(extensionId: string, repoCode: string): Promise<boolean | undefined> {
    try {
      const extensions = await this.easyExtensionService.getExtensionsForRepository(repoCode, getContextPath(), getCSRFHeaders()) as Extension[];
      return extensions.find(({ id }) => id === extensionId)?.lastEventStatus === 'RUNNING';
    } catch {
      return undefined;
    }
  }

  private ask(detail: ExtensionQuestion): void {
    document.dispatchEvent(new CustomEvent(AppEvent.EXTENSION_QUESTION_OPEN, { detail }));
  }

  /**
   * Upgrade a system repository's extension to a specific release. This updates the whole system repository to the
   * chosen release (per-repository semantics), then the extension is installed from it.
   */
  updateToRelease(extension: Extension, release: string, action: EventEmitter<CustomEvent>): void {
    action.emit(new CustomEvent('action', {
      detail: { extensionId: extension.id, eventType: InstallerEventType.UPDATE_REPOSITORY, release },
    }));
  }

  openEventDetails(extension: Extension, repoCode: string): void {
    document.dispatchEvent(
      new CustomEvent(AppEvent.EVENT_DETAILS_OPEN, {
        detail: { extensionId: extension.id, repoCode },
      })
    );
  }
}
