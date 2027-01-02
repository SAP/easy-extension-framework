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

import { Injectable, OnDestroy } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { getContextPath } from '../utils';

export type PageName = 'extensions' | 'repositories';

/** An extension is only known by its id together with its repository */
export interface ExtensionAddress {
  repository: string;
  id: string;
}

/** What a page shows. It is in the query of its address, so that a link, a reload and "back" show the same */
export interface PageAddress {
  /** The chosen repository, empty for all or the first one */
  repository: string;
  search: string;
  /** The extension whose details are open */
  extension: ExtensionAddress | null;
}

@Injectable({ providedIn: 'root' })
export class PageAddressService implements OnDestroy {
  private readonly state = new BehaviorSubject<PageAddress>(readAddress(window.location.search));
  readonly state$ = this.state.asObservable();
  private readonly popHandler = () => this.state.next(readAddress(window.location.search));

  constructor() {
    window.addEventListener('popstate', this.popHandler);
  }

  ngOnDestroy(): void {
    window.removeEventListener('popstate', this.popHandler);
  }

  get current(): PageAddress {
    return this.state.value;
  }

  /** Shows something else on this page. Each change is a step for "back". */
  change(changes: Partial<PageAddress>): void {
    const next = { ...this.state.value, ...changes };
    const query = writeAddress(next);
    if (query === writeAddress(this.state.value)) return;
    window.history.pushState(null, '', window.location.pathname + query);
    this.state.next(next);
  }

  href(page: PageName, address: Partial<PageAddress> = {}): string {
    return `${getContextPath()}/easyhac/${page}/${writeAddress({ repository: '', search: '', extension: null, ...address })}`;
  }
}

/** The values can be anything that somebody has written into a link, so they are only compared and shown as text. */
export function readAddress(query: string): PageAddress {
  const params = new URLSearchParams(query);
  const extension = params.get('extension') ?? '';
  // The code of a repository can have a slash, an id can't
  const slash = extension.lastIndexOf('/');
  return {
    repository: params.get('repository') ?? '',
    search: params.get('search') ?? '',
    extension: slash > 0 && slash < extension.length - 1 ? { repository: extension.slice(0, slash), id: extension.slice(slash + 1) } : null,
  };
}

function writeAddress({ repository, search, extension }: PageAddress): string {
  const params = new URLSearchParams();
  if (repository) params.set('repository', repository);
  if (search) params.set('search', search);
  if (extension) params.set('extension', `${extension.repository}/${extension.id}`);
  const query = params.toString();
  return query ? `?${query}` : '';
}
