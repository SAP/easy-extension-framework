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
  ChangeDetectorRef,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { RepositoryService, InstallerEventType, ScreenService } from '../../services';
import { RepositoryOperationPlan } from '../../models';
import { getCSRFHeaders, getContextPath, handleApiError } from '../../utils';
import { MessagesComponent } from '../messages/messages.component';
import { TranslatePipe } from '../../i18n';

/** What the user has confirmed */
export interface RepositoryOperation {
  eventType: string;
  /** The ids of the extensions that are left out, only for an installation */
  excludedExtensions: string[];
}

/**
 * Shows which extensions an action for a whole repository processes, and in which order, before the user confirms it.
 */
@Component({
  selector: 'app-repository-operation-dialog',
  standalone: true,
  imports: [MessagesComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repository-operation-dialog.component.html',
  styleUrl: './repository-operation-dialog.component.scss',
})
export class RepositoryOperationDialogComponent {
  @Input() repoCode = '';

  /** Emits the action when the user has confirmed it */
  @Output() readonly confirmed = new EventEmitter<RepositoryOperation>();

  isOpen = false;
  isLoading = false;
  eventType = '';
  plan: RepositoryOperationPlan | null = null;

  /** All extensions of the first plan, so one that is left out can be selected again */
  extensions: RepositoryOperationPlan['extensions'] = [];
  readonly excluded = new Set<string>();

  /** Counts the plans, because the answer for an older selection can come later */
  private planNumber = 0;

  protected readonly screen = inject(ScreenService);
  private readonly repositoryService = inject(RepositoryService);
  private readonly cdr = inject(ChangeDetectorRef);

  get canConfirm(): boolean {
    return !this.isLoading && !!this.plan && this.plan.problems.length === 0 && this.plan.extensions.length > 0;
  }

  /** Those of the whole action. The others are shown at their extension. */
  get generalProblems(): string[] {
    const ofExtensions = new Set(this.plan?.extensions.flatMap((extension) => extension.problems ?? []));
    return this.plan?.problems.filter((problem) => !ofExtensions.has(problem)) ?? [];
  }

  /** An extension that is left out has none, because it is not in the current plan. */
  problemsOf(extensionId: string): string[] {
    return this.plan?.extensions.find((extension) => extension.id === extensionId)?.problems ?? [];
  }

  get isInstall(): boolean {
    return this.eventType === InstallerEventType.INSTALL_REPOSITORY;
  }

  get isUninstall(): boolean {
    return this.eventType === InstallerEventType.UNINSTALL_REPOSITORY;
  }

  async open(eventType: string): Promise<void> {
    this.eventType = eventType;
    this.plan = null;
    this.extensions = [];
    this.excluded.clear();
    this.isOpen = true;
    this.extensions = (await this.loadPlan())?.extensions ?? [];
    this.cdr.detectChanges();
  }

  /** Selects an extension or leaves it out. Others can require it, so the server plans again. */
  async select(extensionId: string, selected: boolean): Promise<void> {
    if (selected) {
      this.excluded.delete(extensionId);
    } else {
      this.excluded.add(extensionId);
    }
    await this.loadPlan();
  }

  confirm(): void {
    if (!this.canConfirm) return;
    this.close();
    this.confirmed.emit({ eventType: this.eventType, excludedExtensions: [...this.excluded] });
  }

  close(): void {
    this.isOpen = false;
    this.cdr.detectChanges();
  }

  private async loadPlan(): Promise<RepositoryOperationPlan | null> {
    const planNumber = ++this.planNumber;
    let plan: RepositoryOperationPlan | null = null;
    this.isLoading = true;
    this.cdr.detectChanges();
    try {
      plan = await this.repositoryService.getOperationPlan(this.repoCode, this.eventType, getContextPath(), getCSRFHeaders(), [...this.excluded]);
    } catch (error: any) {
      handleApiError(error, `RepoOperation ${this.repoCode}`, 'Failed to plan the action');
    }
    if (planNumber !== this.planNumber) return plan;
    this.plan = plan;
    this.isLoading = false;
    this.cdr.detectChanges();
    return plan;
  }
}
