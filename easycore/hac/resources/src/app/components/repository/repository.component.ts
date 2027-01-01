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
import { EasyEventService, EasyExtensionService, EasyInstallerService, ExtensionActionService, InstallerEventType, RunningEventPollerService } from '../../services';
import { getCSRFHeaders, getContextPath, handleApiError, notifyResponse, createLogger } from '../../utils';
import { AppEvent } from '../../constants';
import { ExtensionListComponent } from '../extension-list/extension-list.component';
import { ExtensionGridComponent } from '../extension-grid/extension-grid.component';
import { RepositoryOperation, RepositoryOperationDialogComponent } from '../repository-operation-dialog/repository-operation-dialog.component';
import { VALUE_STATE_BY_STATUS } from '../../ui';
import { TranslatePipe } from '../../i18n';

const OPERATION_POLL_INTERVAL_MS = 3_000;
const UPDATE_POLL_INTERVAL_MS = 1_000;

/**
 * Per-repository extension list component. Registered as the <repo-ext> custom element.
 */
@Component({
  selector: 'app-repository',
  standalone: true,
  imports: [ExtensionListComponent, ExtensionGridComponent, RepositoryOperationDialogComponent, AsyncPipe, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './repository.component.html',
  styleUrl: './repository.component.scss',
})
export class RepositoryComponent implements OnInit, OnDestroy {
  @Input() repoCode = '';
  @Input() repoValidated = true;
  @Input() repoUpdateBusy = false;
  @Input() repoSystem = false;
  @Input() repoBulkOperations = false;
  @Input() repoRunningEventId = '';

  @Output() readonly update = new EventEmitter<void>();
  busy = false;
  viewMode: 'table' | 'grid' = 'grid';
  filteredExtensions$!: Observable<Extension[]>;

  /** The last action for all extensions, while and after it is running */
  operationEvent: any = null;
  operationRunning = false;

  /** False until the repository is updated for the first time */
  extensionsKnown = false;
  /** The actions for all extensions that would do something */
  availableOperations: Record<string, boolean> = {};

  readonly valueStateByStatus = VALUE_STATE_BY_STATUS;
  readonly operations = [
    { eventType: InstallerEventType.INSTALL_REPOSITORY, icon: 'download', design: 'Default' },
    { eventType: InstallerEventType.RELOAD_REPOSITORY, icon: 'synchronize', design: 'Default' },
    { eventType: InstallerEventType.UNINSTALL_REPOSITORY, icon: 'delete', design: 'Negative' },
  ];

  private readonly filterSubject = new BehaviorSubject<string>('');
  private readonly easyExtensionService = inject(EasyExtensionService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly easyEventService = inject(EasyEventService);
  private readonly extensionActions = inject(ExtensionActionService);
  private readonly extensionStore = inject(ExtensionStoreService);
  private readonly poller = inject(RunningEventPollerService);
  private readonly cdr = inject(ChangeDetectorRef);
  private logger = createLogger('Repository');
  private readonly subscriptions = new Subscription();
  private operationTimer: ReturnType<typeof setTimeout> | undefined;
  private destroyed = false;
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

    this.subscriptions.add(
      this.extensionStore.extensions$.subscribe(extensions => {
        this.updateOperations(extensions.filter((ext) => ext.repoCode === this.repoCode));
        this.cdr.markForCheck();
      })
    );

    this.getExtensions();
    if (this.repoRunningEventId) {
      this.followOperation(this.repoRunningEventId);
    }
    document.addEventListener(AppEvent.EXTENSION_REFRESH, this.refreshHandler);
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    clearTimeout(this.operationTimer);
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

  /** Installs, reloads or uninstalls all extensions of the repository. An installation can leave some out. */
  async processRepository({ eventType, excludedExtensions }: RepositoryOperation): Promise<void> {
    this.operationRunning = true;
    this.operationEvent = null;
    this.cdr.detectChanges();
    try {
      const response: any = await this.easyInstallerService.processRepository(eventType, this.repoCode, getContextPath(), getCSRFHeaders(), excludedExtensions);
      notifyResponse(response);
      await this.followOperation(response.eventId);
    } catch (error: any) {
      this.operationRunning = false;
      handleApiError(error, `RepoExt ${this.repoCode}`, 'Failed to perform action');
      this.cdr.detectChanges();
    }
  }

  openOperationDetails(): void {
    document.dispatchEvent(new CustomEvent(AppEvent.EVENT_DETAILS_OPEN, { detail: { eventId: this.operationEvent.eventId } }));
  }

  /** Shows the state of the event and of the extensions until the event has ended. */
  private async followOperation(eventId: string): Promise<void> {
    this.operationRunning = true;
    let running = true;
    try {
      this.operationEvent = await this.easyEventService.getEvent(eventId, getContextPath(), getCSRFHeaders());
      running = this.operationEvent.status === 'RUNNING';
    } catch (error: any) {
      // The server can be busy, the next try shows the state
      this.logger.debug(`Failed to read event '${eventId}'`, error);
    }
    if (this.destroyed) return;
    await this.getExtensions();
    if (this.destroyed) return;
    if (running) {
      this.operationTimer = setTimeout(() => this.followOperation(eventId), OPERATION_POLL_INTERVAL_MS);
    } else {
      this.operationRunning = false;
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
        return this.changeRelease(extensionId, release!);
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

  /** Updates the repository to the release and installs the extension from it. A reload would keep the code that is installed. */
  private async changeRelease(extensionId: string, release: string): Promise<any> {
    const update: any = await this.easyInstallerService.updateRepositoryToRelease(this.repoCode, release, getContextPath(), getCSRFHeaders());
    await this.waitForUpdate(update.eventId);
    await this.getExtensions();
    const extension = this.extensionStore.extensions.find((ext) => ext.repoCode === this.repoCode && ext.id === extensionId);
    if (extension?.configurationSchema) {
      // The release can have new settings, so the wizard asks for them and starts the installation
      this.extensionActions.install(extension, this.repoCode, new EventEmitter<CustomEvent>());
      return update;
    }
    return this.easyInstallerService.installExtension(this.repoCode, extensionId, undefined, getContextPath(), getCSRFHeaders());
  }

  /** The other nodes of a cluster update later than the one that answers. Until then the server refuses an installation. */
  private async waitForUpdate(eventId: string): Promise<void> {
    let status = 'RUNNING';
    while (status === 'RUNNING' && !this.destroyed) {
      try {
        status = (await this.easyEventService.getEvent(eventId, getContextPath(), getCSRFHeaders()) as any).status;
      } catch (error: any) {
        // The server can be busy, the next try shows the state
        this.logger.debug(`Failed to read event '${eventId}'`, error);
      }
      if (status === 'RUNNING') {
        await new Promise((resolve) => setTimeout(resolve, UPDATE_POLL_INTERVAL_MS));
      }
    }
    if (status !== 'SUCCESS') {
      throw new Error(`The repository could not be updated, so the extension was not changed. EventId: ${eventId}`);
    }
  }

  private updateOperations(extensions: Extension[]): void {
    const installed = extensions.some((ext) => ext.installed);
    this.extensionsKnown = extensions.length > 0;
    this.availableOperations = {
      [InstallerEventType.INSTALL_REPOSITORY]: extensions.some((ext) => ext.installationNeeded),
      [InstallerEventType.RELOAD_REPOSITORY]: installed,
      [InstallerEventType.UNINSTALL_REPOSITORY]: installed,
    };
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
    return (
        (extension.name?.toLowerCase().includes(filter) ?? false) ||
        (extension.description?.toLowerCase().includes(filter) ?? false) ||
        (extension.tags?.some((tag) => tag.toLowerCase().includes(filter)) ?? false) ||
        (extension.authors?.some((author) => author.toLowerCase().includes(filter)) ?? false)
    );
  }
}
