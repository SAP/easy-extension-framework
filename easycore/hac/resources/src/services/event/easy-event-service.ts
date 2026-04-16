/**
 * Service for managing Easy Event operations
 */
import { BaseService } from '../common/base-service';

export default class EasyEventService extends BaseService {
  /**
   * Get event details for a specific extension in a repository
   * @param repository - The repository code
   * @param extension - The extension code
   * @param context - The application context path
   * @param headers - Request headers with CSRF token
   * @returns Promise resolving to the event details
   */
  getEventDetails(repository: string, extension: string, context: string, headers: Headers) {
    const url = `${context}/easyhac/event/latest/extension/${extension}/repository/${repository}`;
    return this.easyHacApiService.get(url, headers);
  }
}
