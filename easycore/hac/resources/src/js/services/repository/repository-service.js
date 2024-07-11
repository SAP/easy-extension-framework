import { EasyHacApiService } from '../common/easy-hac-api-service';

export default class RepositoryService {
  constructor() {
    this.easyHacApiService = new EasyHacApiService();
  }

  async getRepositories(context, headers) {
    const url = `${context}/easyhac/repositories/list`;
    return await this.easyHacApiService.get(url, headers);
  }

  updateRepository(repositoryCode, context, headers) {
    const url = `${context}/easyhac/repositories/${repositoryCode}/update`;
    return this.easyHacApiService.post(url, headers);
  }
}
