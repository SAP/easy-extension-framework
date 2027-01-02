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
import { LANGUAGES } from './languages';

const ENGLISH = 'en';
const LOAD_TIMEOUT_MS = 5_000;

@Injectable({ providedIn: 'root' })
export class TranslationService {
  private currentLang = ENGLISH;
  /** The language with its region, for dates and numbers */
  private locale = localeFor(ENGLISH);
  private translations: Record<string, Record<string, string>> = {
    en: EN_TRANSLATIONS,
  };

  /**
   * Loads the texts of the first language of the browser that there are texts for.
   * @param path the path of the directory with the files
   */
  async load(path: string, available: readonly string[] = LANGUAGES): Promise<void> {
    const language = browserLanguages().map(baseOf).find((name) => name === ENGLISH || available.includes(name)) ?? ENGLISH;
    if (language !== ENGLISH) {
      try {
        const response = await fetch(`${path}/${language}.json`, { signal: AbortSignal.timeout(LOAD_TIMEOUT_MS) });
        if (!response.ok) throw new Error(`Status ${response.status}`);
        this.registerTranslations(language, await response.json());
      } catch (error) {
        // The page works in English too
        console.warn(`The texts for '${language}' could not be loaded`, error);
      }
    }
    this.setLanguage(language);
  }

  setLanguage(lang: string): void {
    if (this.translations[lang]) {
      this.currentLang = lang;
      this.locale = localeFor(lang);
    }
  }

  getLanguage(): string {
    return this.currentLang;
  }

  registerTranslations(lang: string, translations: Record<string, string>): void {
    this.translations[lang] = translations;
  }

  /** A text that the language does not have is shown in English. One without any text is a name from the server, which is at the end of the key. */
  translate(key: string, params?: Record<string, string | number>): string {
    const value = this.translations[this.currentLang]?.[key] || EN_TRANSLATIONS[key] || key.slice(key.lastIndexOf('.') + 1);
    if (!params) return value;
    return value.replace(/\{(\w+)\}/g, (_, name) => {
      const param = params[name];
      return typeof param === 'number' ? new Intl.NumberFormat(this.locale).format(param) : param ?? `{${name}}`;
    });
  }

  /** A time in the language of the texts, empty if there is none */
  formatTime(time: string | number | Date | null | undefined, options: Intl.DateTimeFormatOptions = { dateStyle: 'medium', timeStyle: 'medium' }): string {
    if (time === null || time === undefined || time === '') return '';
    const date = new Date(time);
    return isNaN(date.getTime()) ? String(time) : new Intl.DateTimeFormat(this.locale, options).format(date);
  }
}

const baseOf = (language: string): string => language.toLowerCase().split('-')[0];

const browserLanguages = (): readonly string[] => navigator.languages?.length ? navigator.languages : [navigator.language || ENGLISH];

const localeFor = (language: string): string => browserLanguages().find((name) => baseOf(name) === language) ?? language;
