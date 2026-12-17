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
import { Injectable, inject } from '@angular/core';
import { Extension } from '../models';
import { DESIGN_BY_STATUS, PROGRESS_STYLE_BY_STATUS } from '../ui';
import { TranslationService } from '../i18n/translation.service';

@Injectable({ providedIn: 'root' })
export class ExtensionDisplayService {
  private readonly t = inject(TranslationService);

  installIcon(extension: Extension): string {
    if (extension.installed && extension.localRepo) return 'synchronize';
    return 'download';
  }

  installDesign(extension: Extension): string {
    // Up-to-date (disabled state) — looks like install (green) to signal "nothing to do"
    if (extension.installed && !extension.localRepo &&
        extension.revision?.installed === extension.revision?.available) return 'Positive';
    if (!extension.installed) return 'Positive';  // fresh install — green
    return 'Emphasized';                            // update available or local sync — blue
  }

  installTooltip(extension: Extension): string {
    if (extension.installed && extension.localRepo) {
      return this.t.translate('extensionRow.updateLatest');
    }
    return this.t.translate('extensionRow.installVersion', {
      version: extension.version?.available ?? '',
      revision: extension.revision?.available ?? '',
    });
  }

  installedVersionLabel(extension: Extension, repoRelease?: string): string {
    if (extension.localRepo) return this.t.translate('common.local');
    if (extension.installed) {
      if (extension.system && repoRelease) return repoRelease;
      return `${extension.version?.installed}@${extension.revision?.installed}`;
    }
    return '-';
  }

  availableVersionLabel(extension: Extension): string {
    if (extension.localRepo) return this.t.translate('common.local');
    return extension.version?.available
      ? `${extension.version.available}@${extension.revision?.available ?? ''}`
      : '-';
  }

  progressStyle(extension: Extension): string {
    return PROGRESS_STYLE_BY_STATUS[extension.lastEventStatus ?? ''] ?? 'Information';
  }

  eventButtonDesign(extension: Extension): string {
    return DESIGN_BY_STATUS[extension.lastEventStatus as keyof typeof DESIGN_BY_STATUS] ?? 'Default';
  }

  isRunning(extension: Extension): boolean {
    return extension.lastEventStatus === 'RUNNING';
  }
}
