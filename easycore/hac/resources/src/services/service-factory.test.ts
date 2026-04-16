import { describe, it, expect, beforeEach } from 'vitest';
import { ServiceFactory } from './service-factory';

describe('ServiceFactory', () => {
  beforeEach(() => {
    // Reset the singleton between tests
    (ServiceFactory as any).apiService = null;
  });

  describe('getApiService', () => {
    it('should return an instance of EasyHacApiService', () => {
      const service = ServiceFactory.getApiService();

      expect(service).toBeDefined();
      expect(service).toHaveProperty('get');
      expect(service).toHaveProperty('post');
      expect(service).toHaveProperty('postEntity');
    });

    it('should return the same instance on multiple calls (singleton)', () => {
      const service1 = ServiceFactory.getApiService();
      const service2 = ServiceFactory.getApiService();

      expect(service1).toBe(service2);
    });

    it('should create only one instance', () => {
      const service1 = ServiceFactory.getApiService();
      const service2 = ServiceFactory.getApiService();
      const service3 = ServiceFactory.getApiService();

      expect(service1).toBe(service2);
      expect(service2).toBe(service3);
    });
  });
});
