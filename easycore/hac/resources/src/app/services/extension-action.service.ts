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
import { Injectable, EventEmitter } from '@angular/core';
import { Extension } from '../models';
import { InstallerEventType } from '../services';
import { AppEvent } from '../constants';

@Injectable({ providedIn: 'root' })
export class ExtensionActionService {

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

  reload(extension: Extension, action: EventEmitter<CustomEvent>): void {
    action.emit(new CustomEvent('action', {
      detail: { extensionId: extension.id, eventType: InstallerEventType.RELOAD_EXTENSION },
    }));
  }

  uninstall(extension: Extension, action: EventEmitter<CustomEvent>): void {
    action.emit(new CustomEvent('action', {
      detail: { extensionId: extension.id, eventType: InstallerEventType.UNINSTALL_EXTENSION },
    }));
  }

  /**
   * Upgrade a system repository's extension to a specific release. This updates the whole system repository to the
   * chosen release (per-repository semantics), then the extensions are upgraded from it.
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
