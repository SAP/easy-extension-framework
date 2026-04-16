/**
 * Mock data for extensions
 */

export interface MockExtension {
  id: string;
  code?: string;
  name: string;
  version?: {
    available?: string;
    installed?: string;
  };
  revision?: {
    available?: string;
    installed?: string;
  };
  repoCode?: string;
  localRepo?: boolean;
  installed?: boolean;
  orphaned?: boolean;
  thumbnail?: string;
  description?: string;
  lastEventStatus?: string | null;
  progressPercentage?: string;
  tags?: string[];
  authors?: string[];
  configurationSchema?: any;
}

export const demoExtension: MockExtension = {
  id: 'demo',
  code: 'demo',
  name: 'Demo Extension',
  version: { available: '1.0.0' },
  revision: { available: 'abc123def456' },
  repoCode: 'local',
  localRepo: true,
  installed: false,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/demo/200',
  description: 'A demo extension showcasing Easy HAC capabilities with sample configuration',
  lastEventStatus: 'FAILED',
  progressPercentage: '100',
  tags: ['demo', 'showcase'],
  authors: ['John Doe', 'Jane Smith'],
  configurationSchema: {
    type: 'object',
    title: 'Configuration Options',
    properties: {
      storeUid: {
        type: 'string',
        default: 'electronics',
        description: 'Store unique identifier',
      },
      storeName: {
        type: 'string',
        default: 'Electronics Store',
        description: 'Store display name',
      },
      enableFeatures: {
        type: 'boolean',
        default: true,
        description: 'Enable advanced features',
      },
    },
  },
};

export const easyRestExtension: MockExtension = {
  id: 'easyrest',
  code: 'easyrest',
  name: 'Easy REST API',
  version: { available: '2.1.0' },
  revision: { available: 'xyz789ghi012' },
  repoCode: 'local',
  localRepo: true,
  installed: false,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/easyrest/200',
  description: 'RESTful API extension providing easy-to-use endpoints for common operations',
  lastEventStatus: null,
  progressPercentage: '0',
  tags: ['api', 'rest'],
  authors: ['API Team'],
};

export const flexibleSearchExtension: MockExtension = {
  id: 'flexiblesearch',
  code: 'flexiblesearch',
  name: 'Flexible Search',
  version: { available: '3.0.0', installed: '2.5.0' },
  revision: { available: 'new456xyz', installed: 'old123abc' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/flexiblesearch/200',
  description: 'Advanced search capabilities with flexible query builder and filtering',
  lastEventStatus: 'WARNING',
  progressPercentage: '100',
  tags: ['search', 'query'],
  authors: ['Search Team'],
};

export const helloWorldExtension: MockExtension = {
  id: 'helloworld',
  code: 'helloworld',
  name: 'Hello World',
  version: { available: '1.0.0', installed: '1.0.0' },
  revision: { available: 'hello123', installed: 'hello123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: true,
  thumbnail: 'https://picsum.photos/seed/helloworld/200',
  description: 'Simple hello world extension for testing',
  lastEventStatus: 'SUCCESS',
  progressPercentage: '100',
  tags: ['sample', 'test'],
  authors: ['Developer Team'],
};

export const runningExtension: MockExtension = {
  id: 'helloworld',
  code: 'helloworld',
  name: 'Hello World',
  version: { available: '1.0.0', installed: '1.0.0' },
  revision: { available: 'hello123', installed: 'hello123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: false,
  thumbnail: 'https://picsum.photos/seed/helloworld/200',
  description: 'Simple hello world extension for testing',
  lastEventStatus: 'RUNNING',
  progressPercentage: '45',
  tags: ['sample', 'test'],
  authors: ['Developer Team'],
};

// Generate test extensions
export const testExtensions: MockExtension[] = Array.from({ length: 10 }, (_, i) => ({
  id: `test${i + 1}`,
  code: `test${i + 1}`,
  name: `Test Extension ${i + 1}`,
  version: { available: '1.0.0', installed: '1.0.0' },
  revision: { available: 'test123', installed: 'test123' },
  repoCode: 'local',
  localRepo: true,
  installed: true,
  orphaned: i % 2 === 0,
  thumbnail: `https://picsum.photos/seed/test${i + 1}/200`,
  description: `Test extension ${i + 1} for development and testing purposes`,
  lastEventStatus: 'SUCCESS',
  progressPercentage: '100',
  tags: ['test'],
  authors: ['Test Team'],
}));

export const localRepoExtensions: MockExtension[] = [
  demoExtension,
  easyRestExtension,
  flexibleSearchExtension,
  helloWorldExtension,
  ...testExtensions,
];

export const remoteRepoExtensions: MockExtension[] = [
  {
    id: 'coin-exchange-rate',
    code: 'coin-exchange-rate',
    name: 'Coin Exchange Rate',
    version: { available: '2.0.0' },
    revision: { available: 'coin789' },
    repoCode: 'default',
    localRepo: false,
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/seed/coin/200',
    description: 'Real-time currency exchange rate integration',
    lastEventStatus: null,
    progressPercentage: '0',
    tags: ['finance', 'currency'],
    authors: ['Finance Team'],
  },
  {
    id: 'payment-gateway',
    code: 'payment-gateway',
    name: 'Payment Gateway',
    version: { available: '3.5.0', installed: '3.0.0' },
    revision: { available: 'pay456new', installed: 'pay123old' },
    repoCode: 'default',
    localRepo: false,
    installed: true,
    orphaned: false,
    thumbnail: 'https://picsum.photos/seed/payment/200',
    description: 'Multi-provider payment gateway integration',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
    tags: ['payment', 'integration'],
    authors: ['Payment Team'],
  },
];
