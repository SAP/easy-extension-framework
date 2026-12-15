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
import { EN_TRANSLATIONS } from './en';

@Injectable({ providedIn: 'root' })
export class TranslationService {
  private currentLang = 'en';
  private translations: Record<string, Record<string, string>> = {
    en: EN_TRANSLATIONS,
  };

  setLanguage(lang: string): void {
    if (this.translations[lang]) {
      this.currentLang = lang;
    }
  }

  getLanguage(): string {
    return this.currentLang;
  }

  registerTranslations(lang: string, translations: Record<string, string>): void {
    this.translations[lang] = translations;
  }

  translate(key: string, params?: Record<string, string>): string {
    const value = this.translations[this.currentLang]?.[key] ?? key;
    if (!params) return value;
    return value.replace(/\{(\w+)\}/g, (_, paramKey) => params[paramKey] ?? `{${paramKey}}`);
  }
}
