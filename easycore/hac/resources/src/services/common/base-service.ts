/**
 * Base service class that provides common functionality for all services
 */
import { ServiceFactory } from '../service-factory';
import type { EasyHacApiService } from './easy-hac-api-service';

export abstract class BaseService {
  protected easyHacApiService: EasyHacApiService;

  constructor() {
    this.easyHacApiService = ServiceFactory.getApiService();
  }
}
