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

import { Component, CUSTOM_ELEMENTS_SCHEMA, Input, ViewEncapsulation, inject } from '@angular/core';
import { TranslatePipe, TranslationService } from '../../i18n';
import { PageAddressService, PageName } from '../../services';
import { RepositoriesComponent } from '../repositories/repositories.component';

const GUIDE = 'https://sap.github.io/easy-extension-framework/';
const PAGES: { name: PageName; help: string }[] = [
  { name: 'extensions', help: `${GUIDE}installing-an-easy-extension/` },
  { name: 'repositories', help: `${GUIDE}updating-the-repository/` },
];

@Component({
  selector: 'app-easy-hac',
  standalone: true,
  imports: [RepositoriesComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './easy-hac.component.html',
  styleUrl: './easy-hac.component.scss',
})
export class EasyHacComponent {
  readonly pages = PAGES;
  readonly language = inject(TranslationService).getLanguage();
  protected readonly address = inject(PageAddressService);
  current = PAGES[1];

  /** The page that the server has named. A name that is not known shows the repositories */
  @Input() set page(name: string) {
    this.current = PAGES.find((page) => page.name === name) ?? PAGES[1];
  }
}
