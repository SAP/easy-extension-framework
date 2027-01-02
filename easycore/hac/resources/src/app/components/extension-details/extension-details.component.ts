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

import { Component, CUSTOM_ELEMENTS_SCHEMA, EventEmitter, Input, Output, ViewEncapsulation, inject } from '@angular/core';
import { Extension } from '../../models';
import { PageAddressService } from '../../services';
import { CoreExtensionDetailComponent } from '../extension-detail/core-extension-detail.component';
import { LocalExtensionDetailComponent } from '../extension-detail/local-extension-detail.component';
import { SystemExtensionDetailComponent } from '../extension-detail/system-extension-detail.component';

/** The dialog with the details of the extension that the address of the page names */
@Component({
  selector: 'app-extension-details',
  standalone: true,
  imports: [CoreExtensionDetailComponent, LocalExtensionDetailComponent, SystemExtensionDetailComponent],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './extension-details.component.html',
})
export class ExtensionDetailsComponent {
  /** Nothing if no extension is chosen */
  @Input() extension: Extension | null = null;
  @Input() busy = false;

  @Output() readonly action = new EventEmitter<CustomEvent>();

  private readonly address = inject(PageAddressService);

  close(): void {
    this.address.change({ extension: null });
  }
}
