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
  OnInit,
  OnDestroy,
  ChangeDetectorRef,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { Observable, BehaviorSubject, combineLatest, Subscription } from 'rxjs';
import { map } from 'rxjs/operators';
import { ExtensionStoreService } from '../../stores';
import { Extension } from '../../models';
import { EasyExtensionService, EasyInstallerService, InstallerEventType } from '../../services';
import { getCSRFHeaders, getContextPath, handleApiError, notifyResponse, notifySuccess, createLogger } from '../../utils';
import { AppEvent } from '../../constants';
import { ExtensionTableComponent } from '../extension-table/extension-table.component';
import { TranslatePipe } from '../../i18n';

/**
 * Per-repository extension list component. Registered as the <repo-ext> custom element.
 * Equivalent of RepoExt.svelte.
 */
@Component({
  selector: 'app-repo-ext',
  standalone: true,
  imports: [ExtensionTableComponent, AsyncPipe, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repo-ext.component.html',
})
export class RepoExtComponent implements OnInit, OnDestroy {
  @Input() repoCode = '';

  busy = false;
  filteredExtensions$!: Observable<Extension[]>;

  private readonly filterSubject = new BehaviorSubject<string>('');
  private readonly easyExtensionService = inject(EasyExtensionService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly cdr = inject(ChangeDetectorRef);
  // Logger is created in ngOnInit so that repoCode @Input() has been set
  private logger = createLogger('RepoExt');
  private pollInterval: number | undefined;
  private pollStartTime: Date | null = null;
  private readonly subscriptions = new Subscription();
  private readonly refreshHandler = this.handleRefreshExtension.bind(this);

  ngOnInit(): void {
    this.logger = createLogger(`RepoExt ${this.repoCode}`);
    this.logger.debug(`Initialising for repo: ${this.repoCode}`);

    this.filteredExtensions$ = combineLatest([
      this.extensionStore.extensions$,
      this.filterSubject.asObservable(),
    ]).pipe(
      map(([extensions, filter]) =>
        extensions
          .filter((ext) => ext.repoCode === this.repoCode)
          .filter((ext) => this.filterExtensions(ext, filter))
      )
    );

    this.getExtensions();
    document.addEventListener(AppEvent.EXTENSION_REFRESH, this.refreshHandler);
  }

  ngOnDestroy(): void {
    this.stopPolling();
    this.subscriptions.unsubscribe();
    document.removeEventListener(AppEvent.EXTENSION_REFRESH, this.refreshHandler);
  }

  filterValueChanged(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.filterSubject.next(input.value.toLowerCase());
  }

  async getExtensions(): Promise<void> {
    this.logger.debug(`Retrieving all extensions from repository '${this.repoCode}' ...`);
    try {
      const exts = await this.easyExtensionService.getExtensionsForRepository(
        this.repoCode,
        getContextPath(),
        getCSRFHeaders()
      );
      this.extensionStore.setExtensions(exts, this.repoCode);
      this.logger.debug(`Retrieved extensions from repository '${this.repoCode}'.`);
    } catch (error: any) {
      handleApiError(error, `RepoExt ${this.repoCode}`, 'Failed to retrieve extensions');
    } finally {
      this.cdr.detectChanges();
    }
  }

  async performAction(event: CustomEvent): Promise<void> {
    this.busy = true;
    this.cdr.detectChanges();

    const { extensionId, eventType, configuration } = event.detail;
    try {
      const response: any = await this.processInstallerEvent(eventType, extensionId, configuration);
      notifyResponse(response);

      if (response.eventId) {
        this.logger.debug(`Event started: ${response.eventId}`);
        this.startPolling();
      }
      this.logger.debug(`Perform action triggered for event type: ${eventType}`);
    } catch (error: any) {
      handleApiError(error, `RepoExt ${this.repoCode}`, 'Failed to perform action');
    } finally {
      await this.getExtensions();
      this.busy = false;
      this.cdr.detectChanges();
    }
  }

  private async processInstallerEvent(
    eventType: string,
    extensionId: string,
    configuration?: any
  ): Promise<any> {
    switch (eventType) {
      case InstallerEventType.INSTALL_EXTENSION:
        return this.easyInstallerService.installExtension(
          this.repoCode,
          extensionId,
          configuration,
          getContextPath(),
          getCSRFHeaders()
        );
      case InstallerEventType.RELOAD_EXTENSION:
        return this.easyInstallerService.reinstallExtension(
          this.repoCode,
          extensionId,
          getContextPath(),
          getCSRFHeaders()
        );
      case InstallerEventType.UNINSTALL_EXTENSION:
        return this.easyInstallerService.uninstallExtension(
          this.repoCode,
          extensionId,
          getContextPath(),
          getCSRFHeaders()
        );
      default:
        return Promise.reject({ message: 'Unknown event type' });
    }
  }

  private startPolling(): void {
    if (this.pollInterval) return;

    this.pollStartTime = new Date();
    this.logger.debug('Starting polling...');

    window.setTimeout(() => {
      this.pollInterval = window.setInterval(async () => {
        const elapsed = new Date().getTime() - (this.pollStartTime?.getTime() ?? 0);
        if (elapsed > 600_000) {
          this.logger.debug('Polling stopped: 10 minute timeout');
          this.stopPolling();
          notifySuccess('Event processing timeout after 10 minutes');
          return;
        }

        await this.getExtensions();

        const stillRunning = this.extensionStore.extensions.some(
          (ext) => ext.repoCode === this.repoCode && ext.lastEventStatus === 'RUNNING'
        );
        if (!stillRunning) {
          this.logger.debug('Polling stopped: No running events');
          this.stopPolling();
          notifySuccess('Event processing completed. Please refer to logs for more details.');
        }
      }, 5000);
    }, 5000);
  }

  private stopPolling(): void {
    if (this.pollInterval) {
      clearInterval(this.pollInterval);
      this.pollInterval = undefined;
      this.pollStartTime = null;
      this.logger.debug('Polling stopped');
    }
  }

  private handleRefreshExtension(e: Event): void {
    const customEvent = e as CustomEvent;
    this.logger.debug(`${AppEvent.EXTENSION_REFRESH} received`, {
      bubbles: customEvent.bubbles,
      config: customEvent.detail?.config,
    });
  }

  private filterExtensions(extension: Extension, filter: string): boolean {
    if (!filter || filter.length <= 3) return true;
    const lowerFilter = filter.toLowerCase();
    return !!(
      (extension.name?.toLowerCase().includes(lowerFilter) ?? false) ||
      (extension.description?.toLowerCase().includes(lowerFilter) ?? false) ||
      (extension.tags?.some((tag) => tag.toLowerCase().includes(lowerFilter)) ?? false) ||
      (extension.authors?.some((author) => author.toLowerCase().includes(lowerFilter)) ?? false)
    );
  }
}
