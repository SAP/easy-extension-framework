/**
 * Service for managing Easy Installer operations
 */
import { BaseService } from '../common/base-service';
import { InstallerEventType } from './installer-event-type';

export default class EasyInstallerService extends BaseService {
  /**
   * Get the installer process URL
   * @param context - The application context path
   * @returns The installer URL
   */
  private getUrl(context: string): string {
    return `${context}/easyhac/installer/process`;
  }

  /**
   * Create installer request payload
   */
  private createRequest(eventType: string, repository: string, extension?: string, configuration?: any): string {
    const payload: any = { eventType, repository };
    if (extension) payload.extension = extension;
    if (configuration) payload.configuration = configuration;
    if (eventType === InstallerEventType.UPDATE_REPOSITORY) payload.async = false;
    return JSON.stringify(payload);
  }

  /**
   * Update a repository from remote
   */
  updateRepository(repository: string, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.UPDATE_REPOSITORY, repository);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Install an extension
   */
  installExtension(repository: string, extension: string, configuration: any, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.INSTALL_EXTENSION, repository, extension, configuration);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Reinstall/reload an extension
   */
  reinstallExtension(repository: string, extension: string, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.RELOAD_EXTENSION, repository, extension);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  /**
   * Uninstall an extension
   */
  async uninstallExtension(repository: string, extension: string, context: string, headers: Headers) {
    const requestEntity = this.createRequest(InstallerEventType.UNINSTALL_EXTENSION, repository, extension);
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }
}
