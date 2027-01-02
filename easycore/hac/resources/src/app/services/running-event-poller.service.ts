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
import { CONNECTION_MESSAGE, clearMessages, createLogger, getContextPath, getCSRFHeaders, isConnectionError, notifyConnectionLost } from '../utils';

const POLL_INTERVAL_MS = 3_000;
const MAX_POLL_INTERVAL_MS = 30_000;
const logger = createLogger('RunningEventPoller');

@Injectable({ providedIn: 'root' })
export class RunningEventPollerService {
  /** Emits the refreshed extension on every successful poll tick */
  readonly extension$ = new Subject<Extension>();

  private timer: ReturnType<typeof setTimeout> | undefined;
  private failures = 0;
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
    if (this.timer && this.currentId === extensionId && this.currentRepoCode === repoCode) return;

    // Stop any existing poll first (different extension)
    this.stopPolling();

    this.currentId = extensionId;
    this.currentRepoCode = repoCode;
    logger.debug(`Starting poll for extension '${extensionId}' in repo '${repoCode}'`);

    this.failures = 0;
    this.schedule();
  }

  /** After an error the pauses get longer, so that a server that starts again is not asked all the time */
  private schedule(): void {
    const delay = Math.min(MAX_POLL_INTERVAL_MS, POLL_INTERVAL_MS * 2 ** this.failures);
    this.timer = setTimeout(() => this.poll(), delay);
  }

  private async poll(): Promise<void> {
    const abortController = new AbortController();
    this.abortController = abortController;
    try {
      const exts = await this.extensionService.getExtensionsForRepository(
        this.currentRepoCode!,
        getContextPath(),
        getCSRFHeaders(),
        abortController.signal
      ) as Extension[];
      if (abortController.signal.aborted) return;
      this.failures = 0;
      clearMessages(CONNECTION_MESSAGE);

      const updated = exts.find(e => e.id === this.currentId);
      if (updated) {
        this.extensionStore.updateExtension(updated.id, { ...updated, repoCode: this.currentRepoCode });
        this.extension$.next({ ...updated, repoCode: this.currentRepoCode });

        if (updated.lastEventStatus !== 'RUNNING') {
          logger.debug(`Polling stopped: extension '${this.currentId}' is no longer RUNNING (${updated.lastEventStatus})`);
          this.stopPolling();
        }
      }
    } catch (e: any) {
      if (e?.name === 'AbortError' || abortController.signal.aborted) return;
      logger.debug('Poll tick failed, retrying after a longer pause', e);
      this.failures++;
      if (isConnectionError(e)) notifyConnectionLost();
    }
    // Something else can be polled now
    if (this.abortController === abortController) this.schedule();
  }

  stopPolling(): void {
    this.abortController?.abort();
    this.abortController = undefined;
    if (this.timer) {
      clearTimeout(this.timer);
      this.timer = undefined;
      logger.debug(`Polling stopped for extension '${this.currentId}'`);
    }
    this.currentId = undefined;
    this.currentRepoCode = undefined;
  }

  get isPolling(): boolean {
    return !!this.timer;
  }

  get pollingForId(): string | undefined {
    return this.currentId;
  }
}
