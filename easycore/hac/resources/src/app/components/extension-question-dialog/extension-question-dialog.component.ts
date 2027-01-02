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
  OnDestroy,
  ChangeDetectorRef,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { AppEvent } from '../../constants';
import { TranslatePipe } from '../../i18n';
import { ExtensionOperationPlan } from '../../models';
import { EasyExtensionService, EasyInstallerService, ExtensionActionService, InstallerEventType, ScreenService } from '../../services';
import type { ExtensionQuestion } from '../../services/extension-action.service';
import { getContextPath, getCSRFHeaders, getErrorReasons } from '../../utils';

/**
 * Says what an uninstallation, a reload or the way back to an older release would do, and starts it only when the user has confirmed it.
 * A reload that touches no other extension is started without a question.
 */
@Component({
  selector: 'app-extension-question-dialog',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-question-dialog.component.html',
  styleUrl: './extension-question-dialog.component.scss',
})
export class ExtensionQuestionDialogComponent implements OnInit, OnDestroy {
  isOpen = false;
  isLoading = false;
  isSending = false;
  question: ExtensionQuestion | null = null;
  plan: ExtensionOperationPlan | null = null;

  /** Why the plan could not be read */
  planErrors: string[] = [];
  /** Why the server has refused the action */
  reasons: string[] = [];

  protected readonly screen = inject(ScreenService);
  private readonly easyExtensionService = inject(EasyExtensionService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly actions = inject(ExtensionActionService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly openHandler = (event: Event) => this.open((event as CustomEvent<ExtensionQuestion>).detail);

  get isUninstall(): boolean {
    return this.question?.eventType === InstallerEventType.UNINSTALL_EXTENSION;
  }

  get isReload(): boolean {
    return this.question?.eventType === InstallerEventType.RELOAD_EXTENSION;
  }

  get isDowngrade(): boolean {
    return this.question?.eventType === InstallerEventType.UPDATE_REPOSITORY;
  }

  get name(): string {
    return this.question?.extension.name || this.question?.extension.id || '';
  }

  get installedVersion(): string {
    return this.question?.extension.version?.installed ?? '';
  }

  get installedRelease(): string {
    return this.question?.extension.revision?.installed ?? '';
  }

  get isBlocked(): boolean {
    return !!this.plan?.problems.length;
  }

  get canConfirm(): boolean {
    return this.isDowngrade || (!!this.plan && !this.isBlocked);
  }

  ngOnInit(): void {
    document.addEventListener(AppEvent.EXTENSION_QUESTION_OPEN, this.openHandler);
  }

  ngOnDestroy(): void {
    document.removeEventListener(AppEvent.EXTENSION_QUESTION_OPEN, this.openHandler);
  }

  async open(question: ExtensionQuestion): Promise<void> {
    // The second click of a double click
    if (this.isLoading || this.isSending) return;
    this.question = question;
    this.plan = null;
    this.planErrors = [];
    this.reasons = [];
    // A reload may need no question, so its dialog waits for the answer
    this.isOpen = !this.isReload;
    this.cdr.detectChanges();
    if (!this.isDowngrade) await this.loadPlan();
  }

  async loadPlan(): Promise<void> {
    const { extension, repoCode, eventType } = this.question!;
    this.isLoading = true;
    this.planErrors = [];
    this.cdr.detectChanges();
    try {
      this.plan = await this.easyExtensionService.getOperationPlan(repoCode, extension.id, eventType, getContextPath(), getCSRFHeaders());
    } catch (error: any) {
      console.error('[ExtensionQuestion] Error:', error);
      this.planErrors = getErrorReasons(error, 'Failed to plan the action');
    }
    this.isLoading = false;
    if (this.isReload) {
      if (!this.isOpen && this.canConfirm && !this.plan!.dependents.length) {
        await this.confirm();
        return;
      }
      this.isOpen = true;
    }
    this.cdr.detectChanges();
  }

  async confirm(): Promise<void> {
    if (!this.canConfirm || this.isSending) return;
    const { extension, repoCode, confirmed } = this.question!;
    if (confirmed) {
      this.close();
      confirmed();
      return;
    }
    this.isSending = true;
    this.cdr.detectChanges();
    this.reasons = await this.actions.start(extension.id, repoCode, () =>
      this.isUninstall
        ? this.easyInstallerService.uninstallExtension(repoCode, extension.id, getContextPath(), getCSRFHeaders())
        : this.easyInstallerService.reinstallExtension(repoCode, extension.id, getContextPath(), getCSRFHeaders())
    );
    this.isSending = false;
    // Without a question there is no dialog yet that could show the reasons
    this.isOpen = this.reasons.length > 0;
    this.cdr.detectChanges();
  }

  close(): void {
    this.isOpen = false;
    this.cdr.detectChanges();
  }
}
