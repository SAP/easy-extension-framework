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
import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { Extension } from '../models/extension.model';
import { createLogger } from '../utils';

const logger = createLogger('ExtensionStore');

/**
 * Angular service replacing the Svelte extension store.
 * Uses a BehaviorSubject so all components share the same reactive state.
 */
@Injectable({ providedIn: 'root' })
export class ExtensionStoreService {
  private readonly _extensions = new BehaviorSubject<Extension[]>([]);

  /** Observable stream of all extensions across all repositories */
  readonly extensions$ = this._extensions.asObservable();

  /** Snapshot of the current extensions list */
  get extensions(): Extension[] {
    return this._extensions.getValue();
  }

  /**
   * Set extensions for a specific repository, merging with extensions from other repos.
   */
  setExtensions(extensions: Extension[], repoCode?: string): void {
    const existing = this._extensions.getValue();
    const repo = repoCode || extensions[0]?.repoCode;

    logger.debug(`setExtensions called with ${extensions.length} extensions for repo: ${repo}`);

    if (!repo) {
      logger.debug('No repoCode found, replacing entire store');
      this._extensions.next(extensions);
      return;
    }

    const otherRepoExts = existing.filter((ext) => ext.repoCode !== repo);
    const extensionsWithRepo = extensions.map((ext) => ({ ...ext, repoCode: repo }));
    this._extensions.next([...otherRepoExts, ...extensionsWithRepo]);
  }

  /**
   * Update a single extension by code.
   */
  updateExtension(code: string, updates: Partial<Extension>): void {
    const updated = this._extensions.getValue().map((ext) =>
      ext.code === code ? { ...ext, ...updates } : ext
    );
    this._extensions.next(updated);
  }

  /** Reset the store to empty */
  reset(): void {
    this._extensions.next([]);
  }
}
