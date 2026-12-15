/**
 * Mock data for installation events
 */

export const successEvent = {
  eventId: 'event-success-001',
  extensionId: 'demo',
  repository: 'local',
  repositoryRevision: 'abc123def456',
  extensionVersion: '1.0.0',
  type: 'INSTALL_EXTENSION',
  status: 'SUCCESS',
  startedAt: '2026-04-16T10:00:00Z',
  finishedAt: '2026-04-16T10:05:00Z',
  userId: 'admin',
  masterNodeId: 'node-1',
  masterNodeType: 'ADMIN',
  clusterLogData: {
    ADMIN: [
      {
        localEventId: 'local-event-001',
        nodeId: 'node-1',
        nodeType: 'ADMIN',
        nodeName: 'admin-node-1',
        status: 'SUCCESS',
        startedAt: '2026-04-16T10:00:00Z',
        finishedAt: '2026-04-16T10:05:00Z',
        taskLogs: {
          VALIDATION: {
            status: 'SUCCESS',
            duration: '1.2s',
            logs: ['Validating extension...', 'Checking dependencies...', 'Validation completed successfully'],
          },
          EXTENSIONCOPY: {
            status: 'SUCCESS',
            duration: '2.5s',
            logs: ['Copying extension files...', 'Processing resources...', 'Files copied successfully'],
          },
          LOADBEANS: {
            status: 'SUCCESS',
            duration: '3.8s',
            logs: ['Loading beans...', 'Initializing services...', 'Beans loaded successfully'],
          },
        },
      },
    ],
  },
};

export const failedEvent = {
  eventId: 'event-failed-001',
  extensionId: 'demo',
  repository: 'local',
  repositoryRevision: 'abc123def456',
  extensionVersion: '1.0.0',
  type: 'INSTALL_EXTENSION',
  status: 'FAILED',
  startedAt: '2026-04-16T12:00:00Z',
  finishedAt: '2026-04-16T12:02:00Z',
  userId: 'admin',
  masterNodeId: 'node-1',
  masterNodeType: 'ADMIN',
  clusterLogData: {
    ADMIN: [
      {
        localEventId: 'local-event-002',
        nodeId: 'node-1',
        nodeType: 'ADMIN',
        nodeName: 'admin-node-1',
        status: 'FAILED',
        startedAt: '2026-04-16T12:00:00Z',
        finishedAt: '2026-04-16T12:02:00Z',
        taskLogs: {
          VALIDATION: {
            status: 'SUCCESS',
            duration: '1.1s',
            logs: ['Validating extension...', 'Validation completed'],
          },
          EXTENSIONCOPY: {
            status: 'FAILED',
            duration: '0.5s',
            logs: [
              'Copying extension files...',
              'Error: File not found',
              'ERROR: java.io.FileNotFoundException: extension.jar not found',
              'Stacktrace: at ExtensionInstaller.copyFiles(ExtensionInstaller.java:123)',
            ],
          },
        },
      },
    ],
  },
};

export const runningEvent = {
  eventId: 'event-running-001',
  extensionId: 'demo',
  repository: 'local',
  repositoryRevision: 'abc123def456',
  extensionVersion: '1.0.0',
  type: 'INSTALL_EXTENSION',
  status: 'RUNNING',
  startedAt: '2026-04-16T11:00:00Z',
  finishedAt: null,
  userId: 'admin',
  masterNodeId: 'node-1',
  masterNodeType: 'ADMIN',
  clusterLogData: {
    ADMIN: [
      {
        localEventId: 'local-event-003',
        nodeId: 'node-1',
        nodeType: 'ADMIN',
        nodeName: 'admin-node-1',
        status: 'RUNNING',
        startedAt: '2026-04-16T11:00:00Z',
        finishedAt: null,
        taskLogs: {
          VALIDATION: {
            status: 'SUCCESS',
            duration: '1.0s',
            logs: ['Validating extension...', 'Validation completed'],
          },
          EXTENSIONCOPY: {
            status: 'RUNNING',
            duration: null,
            logs: ['Copying extension files...', 'Progress: 45%', 'Processing large files...'],
          },
        },
      },
    ],
  },
};

export const warningEvent = {
  eventId: 'event-warning-001',
  extensionId: 'flexiblesearch',
  repository: 'local',
  repositoryRevision: 'new456xyz',
  extensionVersion: '3.0.0',
  type: 'INSTALL_EXTENSION',
  status: 'WARNING',
  startedAt: '2026-04-16T13:00:00Z',
  finishedAt: '2026-04-16T13:03:00Z',
  userId: 'admin',
  masterNodeId: 'node-1',
  masterNodeType: 'ADMIN',
  clusterLogData: {
    ADMIN: [
      {
        localEventId: 'local-event-004',
        nodeId: 'node-1',
        nodeType: 'ADMIN',
        nodeName: 'admin-node-1',
        status: 'WARNING',
        startedAt: '2026-04-16T13:00:00Z',
        finishedAt: '2026-04-16T13:03:00Z',
        taskLogs: {
          VALIDATION: {
            status: 'WARNING',
            duration: '2.1s',
            logs: ['Validating extension...', 'WARN: Deprecated API usage detected', 'Validation completed with warnings'],
          },
          EXTENSIONCOPY: {
            status: 'SUCCESS',
            duration: '1.8s',
            logs: ['Copying extension files...', 'Files copied successfully'],
          },
        },
      },
    ],
  },
};

export const createdEvent = {
  eventId: 'event-created-001',
  extensionId: 'created-ext',
  repository: 'local',
  repositoryRevision: 'cr123',
  extensionVersion: '1.0.0',
  type: 'INSTALL_EXTENSION',
  status: 'CREATED',
  startedAt: '2026-04-16T14:00:00Z',
  finishedAt: null,
  userId: 'admin',
  masterNodeId: 'node-1',
  masterNodeType: 'ADMIN',
  clusterLogData: null,
};

export const mockEvents: Record<string, unknown> = {
  'event-success-001': successEvent,
  'event-running-001': runningEvent,
  'event-failed-001': failedEvent,
  'event-warning-001': warningEvent,
  'event-created-001': createdEvent,
};
