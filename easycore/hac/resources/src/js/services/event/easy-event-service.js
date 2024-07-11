import { EasyHacApiService } from '../common/easy-hac-api-service';

export default class EasyEventService {

  constructor() {
    this.easyHacApiService = new EasyHacApiService();
  }

  async getEventDetails(repository, extension, context, headers) {
    const url = `${context}/easyhac/event/latest/extension/${extension}/repository/${repository}`;
    return await this.easyHacApiService.get(url, headers);
  }
}
