/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

export type EventStatus = 'CREATED' | 'SUCCESS' | 'RUNNING' | 'WARNING' | 'FAILED';

export type DesignType = 'Default' | 'Positive' | 'Information' | 'Attention' | 'Negative';

export type ProgressValueState = 'Success' | 'Warning' | 'Information' | 'Error';

export type TaskName =
  | 'GENERIC'
  | 'UPDATEREPOSITORY'
  | 'SYNCHRONIZEWITHBLOBSTORAGE'
  | 'VALIDATION'
  | 'EXTENSIONCOPY'
  | 'LOADPROPERTIES'
  | 'LOADBEANS'
  | 'IMPEXIMPORT'
  | 'INITSCRIPT'
  | 'VERSIONUPDATE'
  | 'UNLOADPROPERTIES'
  | 'LOADMODELCLASSES'
  | 'EASYTYPE'
  | 'BACKOFFICECONFIGUPDATE'
  | 'BACKOFFICECONFIGUNINSTALL';

export const DESIGN_BY_STATUS: Record<EventStatus, DesignType> = {
  CREATED: 'Default',
  SUCCESS: 'Positive',
  RUNNING: 'Information',
  WARNING: 'Attention',
  FAILED: 'Negative',
};

export const PROGRESS_STYLE_BY_STATUS: Record<string, ProgressValueState> = {
  SUCCESS: 'Success',
  WARNING: 'Warning',
  RUNNING: 'Information',
  FAILED: 'Error',
};

export const TASK_NAME_MAPPING: Record<TaskName, string> = {
  GENERIC: 'Generic',
  UPDATEREPOSITORY: 'Update Repository',
  SYNCHRONIZEWITHBLOBSTORAGE: 'Synchronize with Blob Storage',
  VALIDATION: 'Validation',
  EXTENSIONCOPY: 'Copy Extension',
  LOADPROPERTIES: 'Load Properties',
  LOADBEANS: 'Load Beans',
  IMPEXIMPORT: 'ImpEx Import',
  INITSCRIPT: 'Load Init Script',
  VERSIONUPDATE: 'Version Update',
  UNLOADPROPERTIES: 'Unload Properties',
  LOADMODELCLASSES: 'Load Type Models',
  EASYTYPE: 'Load Easy Types',
  BACKOFFICECONFIGUPDATE: 'Update Backoffice Configurations',
  BACKOFFICECONFIGUNINSTALL: 'Uninstall Backoffice Configurations',
};

export const COLOR_SCHEME_BY_STATUS: Record<string, number> = {
  SUCCESS: 8,
  RUNNING: 5,
  FAILED: 4,
};

export const BADGE_ICON_BY_STATUS: Record<string, string> = {
  SUCCESS: 'accept',
  RUNNING: 'pending',
  FAILED: 'decline',
};
