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
  Input,
  Output,
  EventEmitter,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { Extension } from '../../models';
import { InstallerEventType } from '../../services';
import { DESIGN_BY_STATUS, PROGRESS_STYLE_BY_STATUS } from '../../ui';
import { TranslatePipe } from '../../i18n';
import { TranslationService } from '../../i18n/translation.service';
import { createLogger } from '../../utils';
import { AppEvent } from '../../constants';

/**
 * Single extension row in the table.
 * Equivalent of ExtensionRow.svelte.
 */
@Component({
  selector: '[appExtensionRow]',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-row.component.html',
})
export class ExtensionRowComponent {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  private readonly logger = createLogger('ExtensionRow');
  private readonly translationService = inject(TranslationService);

  get installTooltip(): string {
    if (this.extension.installed && this.extension.localRepo) {
      return this.translationService.translate('extensionRow.updateLatest');
    }
    return this.translationService.translate('extensionRow.installVersion', {
      version: this.extension.version?.available ?? '',
      revision: this.extension.revision?.available ?? '',
    });
  }

  get progressStyle(): string {
    return PROGRESS_STYLE_BY_STATUS[this.extension.lastEventStatus ?? ''] ?? 'Information';
  }

  get eventButtonDesign(): string {
    return DESIGN_BY_STATUS[this.extension.lastEventStatus as keyof typeof DESIGN_BY_STATUS] ?? 'Default';
  }

  handleInstallClick(): void {
    if (this.extension.configurationSchema) {
      document.dispatchEvent(
        new CustomEvent(AppEvent.INSTALL_WIZARD_OPEN, {
          detail: {
            extensionId: this.extension.id,
            extensions: [this.extension],
            repoCode: this.repoCode,
            eventType: InstallerEventType.INSTALL_EXTENSION,
          },
        })
      );
    } else {
      this.dispatchAction(this.extension.id, InstallerEventType.INSTALL_EXTENSION);
    }
  }

  handleReinstallClick(): void {
    this.dispatchAction(this.extension.id, InstallerEventType.RELOAD_EXTENSION);
  }

  handleUninstallClick(): void {
    this.dispatchAction(this.extension.id, InstallerEventType.UNINSTALL_EXTENSION);
  }

  handleEventDetailsClick(): void {
    this.logger.debug('Dispatching event-details event', {
      extensionId: this.extension.id,
      repoCode: this.repoCode,
    });
    document.dispatchEvent(
      new CustomEvent(AppEvent.EVENT_DETAILS_OPEN, {
        detail: { extensionId: this.extension.id, repoCode: this.repoCode },
      })
    );
  }

  private dispatchAction(extensionId: string, eventType: string, configuration?: any): void {
    this.action.emit(
      new CustomEvent('action', { detail: { extensionId, eventType, configuration } })
    );
  }
}
