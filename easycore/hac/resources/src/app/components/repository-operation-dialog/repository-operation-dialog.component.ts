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
import { RepositoryService, InstallerEventType } from '../../services';
import { RepositoryOperationPlan } from '../../models';
import { getCSRFHeaders, getContextPath, handleApiError } from '../../utils';
import { TranslatePipe } from '../../i18n';

/**
 * Shows which extensions an action for a whole repository processes, and in which order, before the user confirms it.
 */
@Component({
  selector: 'app-repository-operation-dialog',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repository-operation-dialog.component.html',
  styleUrl: './repository-operation-dialog.component.scss',
})
export class RepositoryOperationDialogComponent {
  @Input() repoCode = '';

  /** Emits the event type when the user has confirmed the action */
  @Output() readonly confirmed = new EventEmitter<string>();

  isOpen = false;
  isLoading = false;
  eventType = '';
  plan: RepositoryOperationPlan | null = null;

  private readonly repositoryService = inject(RepositoryService);
  private readonly cdr = inject(ChangeDetectorRef);

  get canConfirm(): boolean {
    return !!this.plan && this.plan.problems.length === 0 && this.plan.extensions.length > 0;
  }

  get isUninstall(): boolean {
    return this.eventType === InstallerEventType.UNINSTALL_REPOSITORY;
  }

  async open(eventType: string): Promise<void> {
    this.eventType = eventType;
    this.plan = null;
    this.isLoading = true;
    this.isOpen = true;
    this.cdr.detectChanges();
    try {
      this.plan = await this.repositoryService.getOperationPlan(this.repoCode, eventType, getContextPath(), getCSRFHeaders());
    } catch (error: any) {
      handleApiError(error, `RepoOperation ${this.repoCode}`, 'Failed to plan the action');
    } finally {
      this.isLoading = false;
      this.cdr.detectChanges();
    }
  }

  confirm(): void {
    if (!this.canConfirm) return;
    this.close();
    this.confirmed.emit(this.eventType);
  }

  close(): void {
    this.isOpen = false;
    this.cdr.detectChanges();
  }
}
