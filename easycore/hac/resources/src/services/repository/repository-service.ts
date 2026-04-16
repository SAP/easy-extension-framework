/**
 * Service for managing Easy Repositories
 */
import { BaseService } from '../common/base-service';

export default class RepositoryService extends BaseService {
  /**
   * Get all configured repositories
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the list of repositories
   */
  async getRepositories(context: string, headers: Headers) {
    const url = `${context}/easyhac/repositories/list`;
    return this.easyHacApiService.get(url, headers);
  }

  /**
   * Update a repository from remote
   * @param repositoryCode - The repository code
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the response
   */
  updateRepository(repositoryCode: string, context: string, headers: Headers) {
    const url = `${context}/easyhac/repositories/${repositoryCode}/update`;
    return this.easyHacApiService.post(url, headers);
  }
}
