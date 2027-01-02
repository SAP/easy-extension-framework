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
import { BehaviorSubject, map, distinctUntilChanged } from 'rxjs';
import { Extension } from '../models/extension.model';
import { createLogger } from '../utils';

const logger = createLogger('ExtensionStore');

const byName = (a: Extension, b: Extension) => a.name.localeCompare(b.name);

@Injectable({ providedIn: 'root' })
export class ExtensionStoreService {
  private readonly _extensions = new BehaviorSubject<Extension[]>([]);

  readonly extensions$ = this._extensions.asObservable();

  /** Emits true when any extension across all repos has a RUNNING event */
  readonly globalEventRunning$ = this._extensions.pipe(
    map(exts => exts.some(e => e.lastEventStatus === 'RUNNING')),
    distinctUntilChanged()
  );

  get extensions(): Extension[] {
    return this._extensions.getValue();
  }

  get isAnyEventRunning(): boolean {
    return this._extensions.getValue().some(e => e.lastEventStatus === 'RUNNING');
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
      this._extensions.next([...extensions].sort(byName));
      return;
    }

    const otherRepoExts = existing.filter((ext) => ext.repoCode !== repo);
    const extensionsWithRepo = extensions.map((ext) => ({ ...ext, repoCode: repo }));
    const merged = [...otherRepoExts, ...extensionsWithRepo];
    this._extensions.next(merged.sort(byName));
  }

  /**
   * Update a single extension. Another repository can have one with the same id.
   */
  updateExtension(id: string, updates: Partial<Extension>): void {
    const updated = this._extensions.getValue().map((ext) =>
      ext.id === id && (!updates.repoCode || ext.repoCode === updates.repoCode) ? { ...ext, ...updates } : ext
    );
    this._extensions.next(updated);
  }

  /** Reset the store to empty */
  reset(): void {
    this._extensions.next([]);
  }
}
