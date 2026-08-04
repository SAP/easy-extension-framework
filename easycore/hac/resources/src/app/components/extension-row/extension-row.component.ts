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
import { ExtensionActionService, ExtensionDisplayService } from '../../services';
import { TranslatePipe } from '../../i18n';
import { createLogger } from '../../utils';

@Component({
  selector: 'app-extension-row',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-row.component.html',
  styles: [`
    .ext-row {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.5rem 0.75rem;
      border-bottom: 1px solid var(--sapList_BorderColor);
      background: var(--sapList_Background);
      transition: background 0.1s;
    }
    .ext-row:hover {
      background: var(--sapList_Hover_Background);
    }
    .ext-row-thumbnail { flex: 0 0 40px; }
    .ext-row-name {
      flex: 0 0 160px;
      font-weight: 600;
      font-size: var(--sapFontSize);
      color: var(--sapTextColor);
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }
    .ext-row-name-orphaned { display: flex; align-items: center; gap: 0.25rem; }
    .ext-row-description {
      flex: 1;
      font-size: var(--sapFontSmallSize);
      color: var(--sapContent_LabelColor);
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }
    .ext-row-version {
      flex: 0 0 120px;
      font-size: var(--sapFontSmallSize);
      color: var(--sapContent_LabelColor);
      text-align: center;
      flex-shrink: 0;
    }
    .ext-row-actions { flex: 0 0 auto; min-width: 160px; display: flex; align-items: center; }
    .ext-row-btn-slot { width: 36px; display: flex; align-items: center; justify-content: center; }
    .ext-row-btn-slot + .ext-row-btn-slot { margin-left: 0.25rem; }
    .ext-row-status { flex: 0 0 160px; display: flex; align-items: center; gap: 0.5rem; }
    .ext-row-progress { flex: 1; }
    .ext-row-progress--hidden { visibility: hidden; }
  `],
})
export class ExtensionRowComponent {
  @Input() extension!: Extension;
  @Input() repoCode = '';
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  private readonly logger = createLogger('ExtensionRow');
  private readonly display = inject(ExtensionDisplayService);
  private readonly actions = inject(ExtensionActionService);

  get installTooltip(): string { return this.display.installTooltip(this.extension); }
  get installIcon(): string { return this.display.installIcon(this.extension); }
  get installDesign(): string { return this.display.installDesign(this.extension); }
  get installedVersionLabel(): string { return this.display.installedVersionLabel(this.extension); }
  get progressStyle(): string { return this.display.progressStyle(this.extension); }
  get eventButtonDesign(): string { return this.display.eventButtonDesign(this.extension); }
  get isRunning(): boolean { return this.display.isRunning(this.extension); }

  handleInstallClick(): void { this.actions.install(this.extension, this.repoCode, this.action); }
  handleReloadClick(): void { this.actions.reload(this.extension, this.action); }
  handleUninstallClick(): void { this.actions.uninstall(this.extension, this.action); }

  handleEventDetailsClick(): void {
    this.logger.debug('Dispatching event-details event', { extensionId: this.extension.id, repoCode: this.repoCode });
    this.actions.openEventDetails(this.extension, this.repoCode);
  }
}
