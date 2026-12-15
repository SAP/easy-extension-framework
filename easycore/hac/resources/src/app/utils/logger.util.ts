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

/**
 * Logger utilities for consistent component-scoped logging
 */

/**
 * Creates a logger instance with a component-specific prefix
 * @param componentName - The name of the component for log prefixing
 * @returns Logger instance with debug, info, warn, and error methods
 */
export function createLogger(componentName: string) {
  const prefix = `[${componentName}]`;

  return {
    debug: (...args: any[]) => console.debug(prefix, ...args),
    info: (...args: any[]) => console.info(prefix, ...args),
    warn: (...args: any[]) => console.warn(prefix, ...args),
    error: (...args: any[]) => console.error(prefix, ...args),
  };
}
