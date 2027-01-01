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
  'common.noExtensions': 'No extensions available. Please update the latest from the repository by clicking on the Update button.',
  'common.local': 'Local',

  // Repository polling notifications
  'repo.pollTimeout': 'Event processing timeout after 10 minutes',
  'repo.pollComplete': 'Event processing completed. Please refer to logs for more details.',
  'repo.noRepository': 'No repository configured.',
  'repo.configureMessage': 'Please configure an Easy repository that contains valid Easy extensions.',
  'repo.updateTooltip': 'Retrieve latest extension versions from remote repository',
  'repo.repositories': 'Repositories',

  // Actions for all extensions of a repository
  'repoOperation.INSTALL_REPOSITORY': 'Install all',
  'repoOperation.REINSTALL_REPOSITORY': 'Reload all',
  'repoOperation.UNINSTALL_REPOSITORY': 'Uninstall all',
  'repoOperation.INSTALL_REPOSITORY.description': 'These extensions are not installed or have a newer revision. The selected ones are installed in this order:',
  'repoOperation.REINSTALL_REPOSITORY.description': 'These extensions are installed. They are reloaded in this order:',
  'repoOperation.UNINSTALL_REPOSITORY.description': 'These extensions are installed. They are uninstalled in this order:',
  'repoOperation.INSTALL_REPOSITORY.nothing': 'All extensions of this repository are installed and up to date.',
  'repoOperation.REINSTALL_REPOSITORY.nothing': 'No extension of this repository is installed.',
  'repoOperation.UNINSTALL_REPOSITORY.nothing': 'No extension of this repository is installed.',
  'repoOperation.notPossible': 'This is not possible now:',
  'repoOperation.marked': 'This is not possible now, because the marked extensions have problems.',
  'repoOperation.markedInstall': 'The marked extensions have problems. Correct them, or clear their checkboxes to leave them out.',
  'repoOperation.planError': 'Failed to find out what would be done.',
  'repoOperation.running': 'All extensions are being processed',
  'repoOperation.SUCCESS': 'All extensions have been processed',
  'repoOperation.WARNING': 'All extensions have been processed, with warnings',
  'repoOperation.FAILED': 'Not all extensions could be processed. See the event logs.',
  'repoOperation.extensionEvents': 'Extensions',

  // Extension search and view toggle
  'extension.searchPlaceholder': 'Search an extension...',
  'extension.tableView': 'List view',
  'extension.gridView': 'Grid view',

  // Extension table headers
  'extensionTable.thumbnail': 'Thumbnail',
  'extensionTable.name': 'Name',
  'extensionTable.description': 'Description',
  'extensionTable.installedVersion': 'Installed Version',
  'extensionTable.actions': 'Actions',
  'extensionTable.status': 'Status',

  // Extension card badges
  'extensionCard.installedTitle': 'Extension is installed',
  'extensionCard.orphanedTitle': 'Extension is orphaned (not available in this repository version anymore)',
  'extensionCard.eventStatusTitle': 'Last event status on extension was {status}',
  'extensionRow.openDetails': 'Click to view extension details',
  'extensionRow.orphaned': 'Orphaned',
  'extensionRow.updateLatest': 'Update latest',
  'extensionRow.installVersion': 'Install version {version}@{revision}',
  'extensionRow.reloadTooltip': 'Reload',
  'extensionRow.uninstallTooltip': 'Uninstall',

  // Extension detail dialog
  'extensionDetail.description': 'Description',
  'extensionDetail.descriptionTooltip': 'A brief summary of what this extension does.',
  'extensionDetail.availableVersion': 'Latest Available Version',
  'extensionDetail.availableVersionTooltip': 'Version available in the latest repository snapshot. Click Update on the repository if the expected version is not shown yet.',
  'extensionDetail.installedVersion': 'Installed Version',
  'extensionDetail.installedVersionTooltip': 'The version of this extension currently installed on this server.',
  'extensionDetail.status': 'Status',
  'extensionDetail.statusTooltip': 'Whether this extension is currently installed on this server.',
  'extensionDetail.installed': 'Installed',
  'extensionDetail.notInstalled': 'Not Installed',
  'extensionDetail.lastEvent': 'Last Event',
  'extensionDetail.lastEventTooltip': 'The outcome of the last action performed on this extension.',
  'extensionDetail.nodeStatus': 'Node Status',
  'extensionDetail.nodeStatusTooltip': 'The status of the last event on each running cluster node.',
  'extensionDetail.authors': 'Author(s)',
  'extensionDetail.authorsTooltip': 'The developer(s) who created and maintain this extension.',
  'extensionDetail.tags': 'Tags',
  'extensionDetail.tagsTooltip': 'Keywords that categorize this extension.',
  'extensionDetail.viewEventLogs': 'View Event Logs',
  'extensionDetail.availableReleases': 'Available Releases',
  'extensionDetail.availableReleasesTooltip': 'Releases available in the system repository. Click Refresh to reload the list if the expected release is not shown yet.',
  'extensionDetail.refreshReleases': 'Refresh',
  'extensionDetail.refreshReleasesTooltip': 'Refresh available releases',
  'extensionDetail.upgradeToRelease': 'Upgrade',
  'extensionDetail.upgradeToReleaseTooltip': 'Update the system repository to the selected release and install the extension from it',
  'extensionDetail.downgradeToRelease': 'Downgrade',
  'extensionDetail.downgradeToReleaseTooltip': 'Set the system repository back to the selected release and install the extension from it',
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

  // Event summary panel tooltips
  'eventSummary.eventIdTooltip': 'The unique identifier for this event.',
  'eventSummary.typeOfEventTooltip': 'The kind of operation that was triggered, such as Install or Uninstall.',
  'eventSummary.repositoryTooltip': 'The repository from which this extension was installed or updated.',
  'eventSummary.repositoryRevisionTooltip': 'The specific snapshot version of the repository at the time of the event.',
  'eventSummary.startTimeTooltip': 'When this event began processing.',
  'eventSummary.endTimeTooltip': 'When this event finished processing.',
  'eventSummary.userIdTooltip': 'The user who triggered this event.',

  // Node log detail tooltips
  'nodeLog.localEventIdTooltip': 'The local identifier for this event on this node.',
  'nodeLog.nodeIdTooltip': 'The unique identifier of the cluster node that processed this event.',
  'nodeLog.nodeTypeTooltip': 'The type of cluster node (e.g., primary, background).',
  'nodeLog.nodeNameTooltip': 'The name of the cluster node that processed this event.',
  'nodeLog.statusTooltip': 'The processing outcome on this node.',
  'nodeLog.startTimeTooltip': 'When this node started processing the event.',
  'nodeLog.endTimeTooltip': 'When this node finished processing the event.',

  // Event type mapping
  'eventType.INSTALL_EXTENSION': 'Install Easy Extension',
  'eventType.REINSTALL_EXTENSION': 'Reload Easy Extension',
  'eventType.UNINSTALL_EXTENSION': 'Uninstall Easy Extension',
  'eventType.INSTALL_REPOSITORY': 'Install All Easy Extensions',
  'eventType.REINSTALL_REPOSITORY': 'Reload All Easy Extensions',
  'eventType.UNINSTALL_REPOSITORY': 'Uninstall All Easy Extensions',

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
  'task.RELOADDEPENDENTS': 'Reload Dependent Extensions',
  'task.PROCESSEXTENSIONS': 'Process Extensions',
  'task.LOADMODELCLASSES': 'Load Type Models',
  'task.EASYTYPE': 'Load Easy Types',
  'task.BACKOFFICECONFIGUPDATE': 'Update Backoffice Configurations',
  'task.BACKOFFICECONFIGUNINSTALL': 'Uninstall Backoffice Configurations',
};
