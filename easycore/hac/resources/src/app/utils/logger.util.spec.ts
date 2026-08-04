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

import { createLogger } from './logger.util';

describe('logger.util', () => {
  afterEach(() => jest.restoreAllMocks());

  it('prefixes debug messages with component name', () => {
    const spy = jest.spyOn(console, 'debug');
    const logger = createLogger('MyComponent');
    logger.debug('hello', 42);
    expect(spy).toHaveBeenCalledWith('[MyComponent]', 'hello', 42);
  });

  it('prefixes info messages with component name', () => {
    const spy = jest.spyOn(console, 'info');
    const logger = createLogger('MyComponent');
    logger.info('info msg');
    expect(spy).toHaveBeenCalledWith('[MyComponent]', 'info msg');
  });

  it('prefixes warn messages with component name', () => {
    const spy = jest.spyOn(console, 'warn');
    const logger = createLogger('MyComponent');
    logger.warn('warn msg');
    expect(spy).toHaveBeenCalledWith('[MyComponent]', 'warn msg');
  });

  it('prefixes error messages with component name', () => {
    const spy = jest.spyOn(console, 'error');
    const logger = createLogger('MyComponent');
    logger.error('error msg');
    expect(spy).toHaveBeenCalledWith('[MyComponent]', 'error msg');
  });

  it('creates independent loggers for different component names', () => {
    const spy = jest.spyOn(console, 'debug');
    createLogger('A').debug('msg-a');
    createLogger('B').debug('msg-b');
    expect(spy).toHaveBeenCalledWith('[A]', 'msg-a');
    expect(spy).toHaveBeenCalledWith('[B]', 'msg-b');
  });

  it('supports multiple arguments', () => {
    const spy = jest.spyOn(console, 'debug');
    createLogger('Repo').debug('count:', 5, 'items');
    expect(spy).toHaveBeenCalledWith('[Repo]', 'count:', 5, 'items');
  });
});
