/**
 * Service for managing Easy Extensions
 */
import { BaseService } from '../common/base-service';

export default class EasyExtensionService extends BaseService {
  /**
   * Get all extensions for a specific repository
   * @param repositoryCode - The repository code
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the list of extensions
   */
  getExtensionsForRepository(repositoryCode: string, context: string, headers: Headers) {
    const url = `${context}/easyhac/repositories/${repositoryCode}/extensions`;
    return this.easyHacApiService.get(url, headers);
  }
}
