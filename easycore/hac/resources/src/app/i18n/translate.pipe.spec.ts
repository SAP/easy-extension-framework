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
import { TranslatePipe } from './translate.pipe';
import { TranslationService } from './translation.service';

describe('TranslatePipe', () => {
  let pipe: TranslatePipe;
  let service: TranslationService;

  beforeEach(() => {
    service = new TranslationService();
    pipe = new TranslatePipe(service);
  });

  it('should create', () => {
    expect(pipe).toBeTruthy();
  });

  it('should translate a key', () => {
    expect(pipe.transform('common.close')).toBe('Close');
  });

  it('should return key when not found', () => {
    expect(pipe.transform('nonexistent.key')).toBe('nonexistent.key');
  });

  it('should pass params to the translation service', () => {
    const result = pipe.transform('clusterLog.nodeTypeHeader', { nodeType: 'ADMIN' });
    expect(result).toBe('Cluster Event Details By Node of type - ADMIN');
  });
});
