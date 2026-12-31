/**
 * Mock data for repositories
 */

export interface MockRepository {
  code: string;
  name: string;
  url?: string;
  validated?: boolean;
  description?: string;
  bulkOperationsEnabled?: boolean;
}

export const localRepository: MockRepository = {
  code: 'local',
  name: 'Local Repository',
  url: 'file:///var/hybris/easy/local',
  validated: true,
  description: 'Local file system repository for development',
};

export const defaultRepository: MockRepository = {
  code: 'default',
  name: 'Default Repository',
  url: 'https://extensions.sap.com/repository',
  validated: true,
  description: 'Official SAP extensions repository',
  bulkOperationsEnabled: true,
};

export const testRepository: MockRepository = {
  code: 'test',
  name: 'Test Repository',
  url: 'https://test.extensions.local',
  validated: false,
  description: 'Test repository for QA',
};

export const allRepositories: MockRepository[] = [
  localRepository,
  defaultRepository,
  testRepository,
];
