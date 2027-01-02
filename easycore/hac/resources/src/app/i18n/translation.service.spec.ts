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
import { TestBed } from '@angular/core/testing';
import { readFileSync, readdirSync } from 'node:fs';
import { EN_TRANSLATIONS } from './en';
import { TranslationService } from './translation.service';

describe('TranslationService', () => {
  let service: TranslationService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(TranslationService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should default to English', () => {
    expect(service.getLanguage()).toBe('en');
  });

  it('should translate known keys', () => {
    expect(service.translate('common.close')).toBe('Close');
    expect(service.translate('common.cancel')).toBe('Cancel');
  });

  it('shows the name at the end of an unknown key', () => {
    expect(service.translate('unknown.key')).toBe('key');
  });

  it('should interpolate parameters', () => {
    const result = service.translate('extensionRow.installVersion', {
      version: '2.0.0',
      revision: '5',
    });
    expect(result).toBe('Install version 2.0.0@5');
  });

  it('should keep placeholder when param is missing', () => {
    const result = service.translate('extensionRow.installVersion', { version: '1.0' });
    expect(result).toBe('Install version 1.0@{revision}');
  });

  it('should register and switch to a new language', () => {
    service.registerTranslations('de', { 'common.close': 'Schließen' });
    service.setLanguage('de');
    expect(service.getLanguage()).toBe('de');
    expect(service.translate('common.close')).toBe('Schließen');
  });

  it('should not switch to an unregistered language', () => {
    service.setLanguage('fr');
    expect(service.getLanguage()).toBe('en');
  });

  describe('language of the browser', () => {
    const browser = (...languages: string[]) => vi.spyOn(navigator, 'languages', 'get').mockReturnValue(languages);
    const answer = (texts: unknown, ok = true) => vi.spyOn(globalThis, 'fetch').mockResolvedValue({ ok, status: ok ? 200 : 404, json: async () => texts } as Response);

    afterEach(() => vi.restoreAllMocks());

    it('loads the first language that there are texts for, and shows English for what is missing', async () => {
      browser('sv-SE', 'de-AT', 'en-US');
      const fetched = answer({ 'common.close': 'Schließen', 'common.back': '' });
      await service.load('/static/i18n', ['de', 'fr']);
      expect(fetched.mock.calls[0][0]).toBe('/static/i18n/de.json');
      expect(service.getLanguage()).toBe('de');
      expect(service.translate('common.close')).toBe('Schließen');
      expect(service.translate('common.cancel')).toBe('Cancel');
      expect(service.translate('common.back')).toBe('Back');
    });

    it('loads nothing if English comes first', async () => {
      browser('en-GB', 'de');
      const fetched = answer({});
      await service.load('/static/i18n', ['de']);
      expect(fetched).not.toHaveBeenCalled();
      expect(service.getLanguage()).toBe('en');
    });

    it('stays in English if the texts can not be loaded', async () => {
      browser('de');
      vi.spyOn(console, 'warn').mockImplementation(() => {});
      answer(null, false);
      await service.load('/static/i18n', ['de']);
      expect(service.getLanguage()).toBe('en');
    });

    it('shows times and numbers in the language of the texts', async () => {
      browser('de-DE');
      const time = new Date(2027, 0, 2, 15, 4, 5);
      expect(service.formatTime(time)).toContain('Jan 2, 2027');
      answer({ 'question.reload.confirmAll': '{count} neu laden' });
      await service.load('/static/i18n', ['de']);
      expect(service.formatTime(time)).toBe('02.01.2027, 15:04:05');
      expect(service.translate('question.reload.confirmAll', { count: 1234 })).toBe('1.234 neu laden');
      expect(service.formatTime(null)).toBe('');
      expect(service.formatTime('no time')).toBe('no time');
    });
  });

  it('has an English text for each key in the code', () => {
    const files = readdirSync('src/app', { recursive: true, encoding: 'utf8' }).filter((name) => /\.(html|ts)$/.test(name) && !name.includes('.spec.'));
    const keys = files.flatMap((name) => [...readFileSync(`src/app/${name}`, 'utf8').matchAll(/'([a-z]\w+(?:\.\w+)+)'(?=[^'\n]*\| translate)|translate\('([^']+)'/g)].map((match) => match[1] ?? match[2]));
    expect(keys.length).toBeGreaterThan(100);
    expect(keys.filter((key) => !key.endsWith('.') && !(key in EN_TRANSLATIONS))).toEqual([]);
  });
});
