/**
 * Service factory for creating singleton service instances
 */
import { EasyHacApiService } from './common/easy-hac-api-service';

export class ServiceFactory {
  private static apiService: EasyHacApiService | null = null;

  /**
   * Get the singleton instance of EasyHacApiService
   * @returns The EasyHacApiService instance
   */
  static getApiService(): EasyHacApiService {
    if (!this.apiService) {
      this.apiService = new EasyHacApiService();
    }
    return this.apiService;
  }
}
