/**
 * Installer event types for Easy Extension operations
 */
export const InstallerEventType = {
  UPDATE_REPOSITORY: 'UPDATE_REPOSITORY',
  INSTALL_EXTENSION: 'INSTALL_EXTENSION',
  RELOAD_EXTENSION: 'REINSTALL_EXTENSION',
  UNINSTALL_EXTENSION: 'UNINSTALL_EXTENSION',
} as const;

export type InstallerEventTypeValue = (typeof InstallerEventType)[keyof typeof InstallerEventType];

export const InstallerEventTypeTextMapping: Record<string, string> = {
  UPDATE_REPOSITORY: 'Update Repository',
  INSTALL_EXTENSION: 'Install Extension',
  RELOAD_EXTENSION: 'Reload Extension',
  UNINSTALL_EXTENSION: 'Uninstall Extension',
};
