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
import { Subject } from 'rxjs';
import { Extension } from '../models';
import { EasyExtensionService } from './extension';
import { ExtensionStoreService } from '../stores';
import { getCSRFHeaders, getContextPath, createLogger } from '../utils';

const POLL_INTERVAL_MS = 3_000;
const logger = createLogger('RunningEventPoller');

@Injectable({ providedIn: 'root' })
export class RunningEventPollerService {
  /** Emits the refreshed extension on every successful poll tick */
  readonly extension$ = new Subject<Extension>();

  private interval: ReturnType<typeof setInterval> | undefined;
  private currentId: string | undefined;
  private currentRepoCode: string | undefined;
  private abortController: AbortController | undefined;

  private readonly extensionService = inject(EasyExtensionService);
  private readonly extensionStore = inject(ExtensionStoreService);

  /**
   * Start polling for a specific extension.
   * No-op if already polling for the same extension.
   */
  startPolling(extensionId: string, repoCode: string): void {
    if (this.interval && this.currentId === extensionId) return;

    // Stop any existing poll first (different extension)
    this.stopPolling();

    this.currentId = extensionId;
    this.currentRepoCode = repoCode;
    logger.debug(`Starting poll for extension '${extensionId}' in repo '${repoCode}'`);

    this.interval = setInterval(async () => {
      this.abortController = new AbortController();
      try {
        const exts = await this.extensionService.getExtensionsForRepository(
          this.currentRepoCode!,
          getContextPath(),
          getCSRFHeaders(),
          this.abortController.signal
        ) as Extension[];

        const updated = exts.find(e => e.id === this.currentId);
        if (!updated) return;

        this.extensionStore.updateExtension(updated.id, { ...updated, repoCode: this.currentRepoCode });
        this.extension$.next({ ...updated, repoCode: this.currentRepoCode });

        if (updated.lastEventStatus !== 'RUNNING') {
          logger.debug(`Polling stopped: extension '${this.currentId}' is no longer RUNNING (${updated.lastEventStatus})`);
          this.stopPolling();
        }
      } catch (e: any) {
        if (e?.name === 'AbortError') return;
        logger.debug('Poll tick failed, retrying next interval', e);
      }
    }, POLL_INTERVAL_MS);
  }

  stopPolling(): void {
    this.abortController?.abort();
    this.abortController = undefined;
    if (this.interval) {
      clearInterval(this.interval);
      this.interval = undefined;
      logger.debug(`Polling stopped for extension '${this.currentId}'`);
    }
    this.currentId = undefined;
    this.currentRepoCode = undefined;
  }

  get isPolling(): boolean {
    return !!this.interval;
  }

  get pollingForId(): string | undefined {
    return this.currentId;
  }
}
