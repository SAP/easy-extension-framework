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

  it('should return the key when translation is not found', () => {
    expect(service.translate('unknown.key')).toBe('unknown.key');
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
});
