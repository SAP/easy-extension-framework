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

/**
 * English translations (default language).
 * Keys are organized by component/feature area.
 */
export const EN_TRANSLATIONS: Record<string, string> = {
  // Common
  'common.close': 'Close',
  'common.cancel': 'Cancel',
  'common.back': 'Back',
  'common.next': 'Next',
  'common.install': 'Install',
  'common.update': 'Update',
  'common.loading': 'Loading...',
  'common.noData': 'No Data',
  'common.local': 'Local',

  // Repository tabs
  'repo.noRepository': 'No repository configured.',
  'repo.configureMessage': 'Please configure an Easy repository that contains valid Easy extensions.',
  'repo.updateTooltip': 'Retrieve latest extension versions from remote repository',

  // Extension search
  'extension.searchPlaceholder': 'Search an extension...',

  // Extension table headers
  'extensionTable.thumbnail': 'Thumbnail',
  'extensionTable.name': 'Name',
  'extensionTable.description': 'Description',
  'extensionTable.installedVersion': 'Installed Version',
  'extensionTable.actions': 'Actions',
  'extensionTable.status': 'Status',

  // Extension row
  'extensionRow.orphaned': 'Orphaned',
  'extensionRow.updateLatest': 'Update latest',
  'extensionRow.installVersion': 'Install version {version}@{revision}',
  'extensionRow.reinstallTooltip': 'Update',
  'extensionRow.uninstallTooltip': 'Uninstall',

  // Install wizard
  'wizard.title': 'Wizard',
  'wizard.descriptionStep': 'Description',
  'wizard.configurationStep': 'Configuration',
  'wizard.version': 'Version:',
  'wizard.authors': 'Author(s):',
  'wizard.description': 'Description:',

  // Event details dialog
  'eventDetails.loading': 'Loading...',
  'eventDetails.error': 'Error loading event details',
  'eventDetails.closeTooltip': 'Close',

  // Event summary panel
  'eventSummary.header': 'Event Summary',
  'eventSummary.eventId': 'Event Id',
  'eventSummary.repository': 'Repository',
  'eventSummary.repositoryRevision': 'Repository Revision',
  'eventSummary.extension': 'Extension',
  'eventSummary.extensionVersion': 'Extension Version',
  'eventSummary.typeOfEvent': 'Type of Event',
  'eventSummary.status': 'Status',
  'eventSummary.startTime': 'Start Time',
  'eventSummary.endTime': 'End Time',
  'eventSummary.userId': 'User Id',

  // Cluster log panel
  'clusterLog.header': 'Cluster Event Details By Node Type',
  'clusterLog.preparing': 'Preparing to process event....',
  'clusterLog.nodeTypeHeader': 'Cluster Event Details By Node of type - {nodeType}',

  // Node log detail
  'nodeLog.localEventId': 'Local Event Id',
  'nodeLog.nodeId': 'Node Id',
  'nodeLog.nodeType': 'Node Type',
  'nodeLog.nodeName': 'Node Name',
  'nodeLog.status': 'Status',
  'nodeLog.startTime': 'Start Time',
  'nodeLog.endTime': 'End Time',

  // Task log tabs
  'taskLog.notStarted': 'Task is yet to start processing.',

  // Task name mapping
  'task.GENERIC': 'Generic',
  'task.UPDATEREPOSITORY': 'Update Repository',
  'task.SYNCHRONIZEWITHBLOBSTORAGE': 'Synchronize with Blob Storage',
  'task.VALIDATION': 'Validation',
  'task.EXTENSIONCOPY': 'Copy Extension',
  'task.LOADPROPERTIES': 'Load Properties',
  'task.LOADBEANS': 'Load Beans',
  'task.IMPEXIMPORT': 'ImpEx Import',
  'task.INITSCRIPT': 'Load Init Script',
  'task.VERSIONUPDATE': 'Version Update',
  'task.UNLOADPROPERTIES': 'Unload Properties',
  'task.LOADMODELCLASSES': 'Load Type Models',
  'task.EASYTYPE': 'Load Easy Types',
  'task.BACKOFFICECONFIGUPDATE': 'Update Backoffice Configurations',
  'task.BACKOFFICECONFIGUNINSTALL': 'Uninstall Backoffice Configurations',
};
