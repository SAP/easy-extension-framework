import { EasyHacApiService } from '../common/easy-hac-api-service';
import { InstallerEventType } from './installer-event-type';

export default class EasyInstallerService {

  constructor() {
    this.easyHacApiService = new EasyHacApiService();
  }

  getUrl(context) {
    return `${context}/easyhac/installer/process`;
  }

  updateRepository(repository, context, headers) {
    let requestEntity = JSON.stringify({
      eventType: InstallerEventType.UPDATE_REPOSITORY,
      repository: repository,
      async: false
    });
    headers.append("Content-Type", "application/json");
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  installExtension(repository, extension, configuration, context, headers) {
    let requestEntity = JSON.stringify({
      eventType: InstallerEventType.INSTALL_EXTENSION,
      repository: repository,
      extension: extension,
      configuration: configuration,
    });
    headers.append("Content-Type", "application/json");
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  reinstallExtension(repository, extension, context, headers) {
    let requestEntity = JSON.stringify({
      eventType: InstallerEventType.RELOAD_EXTENSION,
      repository: repository,
      extension: extension,
    });
    headers.append("Content-Type", "application/json");
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }

  async uninstallExtension(repository, extension, context, headers) {
    let requestEntity = JSON.stringify({
      'eventType': InstallerEventType.UNINSTALL_EXTENSION,
      'repository': repository,
      'extension': extension,
    });
    headers.append("Content-Type", "application/json");
    return this.easyHacApiService.postEntity(this.getUrl(context), headers, requestEntity);
  }
}
