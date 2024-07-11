export const DESIGN_BY_STATUS = {
  CREATED: 'Default',
  SUCCESS: 'Positive',
  RUNNING: 'Information',
  WARNING: 'Attention',
  FAILED: 'Negative',
};
export const PROGRESS_STYLE_BY_STATUS = { SUCCESS: 'Success', WARNING: 'Warning', RUNNING: 'Information', FAILED: 'Error' };

export const TASK_NAME_MAPPING = {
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

export const COLOR_SCHEME_BY_STATUS = {
  SUCCESS: 8,
  RUNNING: 5,
  FAILED: 4,
};

export const BADGE_ICON_BY_STATUS = {
  SUCCESS: 'accept',
  RUNNING: 'pending',
  FAILED: 'decline',
};
