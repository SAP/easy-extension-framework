/*
 * [y] hybris Platform
 *
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 *
 * This software is the confidential and proprietary information of SAP
 * ("Confidential Information"). You shall not disclose such Confidential
 * Information and shall use it only in accordance with the terms of the
 * license agreement you entered into with SAP.
 */
import type { DesignType, EventStatus, ProgressValueState, TaskName } from './ui.types';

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

/** The names of UI5 for its value states and tag designs */
export const VALUE_STATE_BY_STATUS: Record<string, string> = {
  SUCCESS: 'Positive',
  WARNING: 'Critical',
  RUNNING: 'Information',
  FAILED: 'Negative',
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
  RELOADDEPENDENTS: 'Reload Dependent Extensions',
  PROCESSEXTENSIONS: 'Process Extensions',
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
