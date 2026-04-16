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
