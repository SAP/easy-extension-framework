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
import { EasyExtensionService, EasyInstallerService, InstallerEventType, RunningEventPollerService } from '../../services';
import { getCSRFHeaders, getContextPath, handleApiError, notifyResponse, createLogger } from '../../utils';
import { AppEvent } from '../../constants';
import { ExtensionListComponent } from '../extension-list/extension-list.component';
import { ExtensionGridComponent } from '../extension-grid/extension-grid.component';
import { TranslatePipe } from '../../i18n';

/**
 * Per-repository extension list component. Registered as the <repo-ext> custom element.
 */
@Component({
  selector: 'app-repository',
  standalone: true,
  imports: [ExtensionListComponent, ExtensionGridComponent, AsyncPipe, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repository.component.html',
  styles: [`
    .repo-ext-container {
      width: 100%;
    }
    .repo-ext-toolbar {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      margin-bottom: 0.5rem;
      flex-wrap: nowrap;
    }
    .repo-ext-search {
      flex: 1;
      min-width: 0;
      max-width: 320px;
    }
  `],
})
export class RepositoryComponent implements OnInit, OnDestroy {
  @Input() repoCode = '';
  @Input() repoValidated = true;
  @Input() repoUpdateBusy = false;

  @Output() readonly update = new EventEmitter<void>();
  busy = false;
  viewMode: 'table' | 'grid' = 'grid';
  filteredExtensions$!: Observable<Extension[]>;

  private readonly filterSubject = new BehaviorSubject<string>('');
  private readonly easyExtensionService = inject(EasyExtensionService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly poller = inject(RunningEventPollerService);
  private readonly cdr = inject(ChangeDetectorRef);
  private logger = createLogger('Repository');
  private readonly subscriptions = new Subscription();
  private readonly refreshHandler = this.handleRefreshExtension.bind(this);

  ngOnInit(): void {
    this.logger = createLogger(`Repository ${this.repoCode}`);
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

    // Disable all action buttons globally when any event is running
    this.subscriptions.add(
      this.extensionStore.globalEventRunning$.subscribe(running => {
        this.busy = running;
        this.cdr.markForCheck();
      })
    );

    this.getExtensions();
    document.addEventListener(AppEvent.EXTENSION_REFRESH, this.refreshHandler);
  }

  ngOnDestroy(): void {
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

    const { extensionId, eventType, configuration, release } = event.detail;
    try {
      const response: any = await this.processInstallerEvent(eventType, extensionId, configuration, release);
      notifyResponse(response);

      if (response.eventId) {
        this.logger.debug(`Event started: ${response.eventId}`);
        // Cards self-poll via ExtensionCardComponent when they detect RUNNING status
      }
      this.logger.debug(`Perform action triggered for event type: ${eventType}`);
    } catch (error: any) {
      handleApiError(error, `RepoExt ${this.repoCode}`, 'Failed to perform action');
    } finally {
      // Stop any running poller before fetching fresh state — prevents race between
      // poller ticks and the authoritative setExtensions() call below
      this.poller.stopPolling();
      await this.getExtensions();
      this.busy = false;
      this.cdr.detectChanges();
    }
  }

  private async processInstallerEvent(
    eventType: string,
    extensionId: string,
    configuration?: any,
    release?: string
  ): Promise<any> {
    switch (eventType) {
      case InstallerEventType.UPDATE_REPOSITORY:
        return this.easyInstallerService.updateRepositoryToRelease(
          this.repoCode,
          release,
          getContextPath(),
          getCSRFHeaders()
        );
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
    return (
        (extension.name?.toLowerCase().includes(lowerFilter) ?? false) ||
        (extension.description?.toLowerCase().includes(lowerFilter) ?? false) ||
        (extension.tags?.some((tag) => tag.toLowerCase().includes(lowerFilter)) ?? false) ||
        (extension.authors?.some((author) => author.toLowerCase().includes(lowerFilter)) ?? false)
    );
  }
}
