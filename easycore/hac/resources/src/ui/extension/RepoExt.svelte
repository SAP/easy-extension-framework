<svelte:options customElement="repo-ext" />

<script lang="ts">
  /*
   * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
   */
  import { onMount, onDestroy } from 'svelte';
  import { extensionStore } from '../../stores/extension-store';
  import type { Extension } from '../../stores/extension-store';
  import EasyExtensionService from '../../services/extension/easy-extension-service';
  import EasyInstallerService from '../../services/installer/easy-installer-service';
  import { InstallerEventType } from '../../services/installer/installer-event-type';
  import { getCSRFHeaders, getContextPath } from '../../utils/http-utils';
  import { handleApiError } from '../../utils/error-utils';
  import { notifyResponse, notifySuccess } from '../../utils/notification-utils';
  import { createLogger } from '../../utils/logger-utils';
  import ExtensionTable from './components/ExtensionTable.svelte';

  // Import UI5 Web Components
  import '@ui5/webcomponents/dist/Input.js';

  // Props
  export let repoCode = '';

  // Services
  const easyExtensionService = new EasyExtensionService();
  const easyInstallerService = new EasyInstallerService();

  // Logger
  const logger = createLogger(`RepoExt ${repoCode}`);

  // State
  let busy = false;
  let filterValue = '';
  let pollInterval: number | undefined;
  let pollStartTime: Date | null = null;

  // Reactive filtered extensions
  $: filteredExtensions = $extensionStore
    .filter((ext) => ext.repoCode === repoCode) // Filter by repository code first
    .filter((ext) => filterExtensions(ext)); // Then filter by search text

  // Debug: Log store and filtered extensions
  $: {
    logger.debug(`Store has ${$extensionStore.length} total extensions`);
    logger.debug(`Filtered to ${filteredExtensions.length} extensions for this repo`);
    if (filteredExtensions.length > 0) {
      logger.debug('First filtered extension:', filteredExtensions[0]);
    }
  }

  // Check if any extensions have running events
  $: hasRunningEvents = $extensionStore.some((ext) => ext.lastEventStatus === 'RUNNING');

  onMount(() => {
    getExtensions();

    // Listen for refresh events
    document.addEventListener('easy-refresh-extension', handleRefreshExtension);
  });

  onDestroy(() => {
    stopPolling();
    document.removeEventListener('easy-refresh-extension', handleRefreshExtension);
  });

  function startPolling() {
    // Don't start if already polling
    if (pollInterval) {
      return;
    }

    pollStartTime = new Date();
    logger.debug('Starting polling...');

    // Start polling after 5 seconds
    pollInterval = window.setTimeout(() => {
      pollInterval = window.setInterval(async () => {
        const elapsed = new Date().getTime() - (pollStartTime?.getTime() || 0);

        // Auto-stop polling after 10 minutes
        if (elapsed > 600000) {
          logger.debug('Polling stopped: 10 minute timeout');
          stopPolling();
          notifySuccess('Event processing timeout after 10 minutes');
          return;
        }

        // Get latest extension status
        await getExtensions();

        // Check if any extensions are still running
        const stillRunning = $extensionStore.some((ext) => ext.repoCode === repoCode && ext.lastEventStatus === 'RUNNING');

        if (!stillRunning) {
          logger.debug('Polling stopped: No running events');
          stopPolling();
          notifySuccess('Event processing completed. Please refer to logs for more details.');
        }
      }, 5000); // Poll every 5 seconds
    }, 5000); // Wait 5 seconds before starting to poll
  }

  function stopPolling() {
    if (pollInterval) {
      clearInterval(pollInterval);
      clearTimeout(pollInterval);
      pollInterval = undefined;
      pollStartTime = null;
      logger.debug('Polling stopped');
    }
  }

  function handleRefreshExtension(e: Event) {
    const customEvent = e as CustomEvent;
    console.log('Refresh Extension bubbles: ' + customEvent.bubbles);
    console.log('Refresh Extension configuration: ' + customEvent.detail?.config);
    // Could trigger getExtensions() here if needed
  }

  async function getExtensions() {
    console.debug(`Retrieving all extensions from repository '${repoCode}' ...`);
    try {
      const exts = await easyExtensionService.getExtensionsForRepository(repoCode, getContextPath(), getCSRFHeaders());
      extensionStore.setExtensions(exts, repoCode); // Pass repoCode explicitly
      console.debug(`Retrieved extensions from repository '${repoCode}'.`);
      console.debug(exts);
    } catch (error: any) {
      handleApiError(error, `RepoExt ${repoCode}`, 'Failed to retrieve extensions');
    }
  }

  async function performAction(event: CustomEvent) {
    busy = true;
    const detail = event.detail;
    const { extensionId, eventType, configuration } = detail;

    try {
      const response: any = await processInstallerEvent(eventType, extensionId, configuration);

      // Show immediate response with eventId
      notifyResponse(response);
      if (response.eventId) {
        logger.debug(`Event started: ${response.eventId}`);

        // Start polling to track event progress
        startPolling();
      }

      logger.debug(`Perform action triggered for event type: ${eventType}`);
    } catch (error: any) {
      handleApiError(error, `RepoExt ${repoCode}`, 'Failed to perform action');
    } finally {
      // Refresh extensions immediately to get initial status
      await getExtensions();
      busy = false;
    }
  }

  async function processInstallerEvent(eventType: string, extensionId: string, configuration?: any) {
    switch (eventType) {
      case InstallerEventType.INSTALL_EXTENSION:
        return easyInstallerService.installExtension(repoCode, extensionId, configuration, getContextPath(), getCSRFHeaders());
      case InstallerEventType.RELOAD_EXTENSION:
        return easyInstallerService.reinstallExtension(repoCode, extensionId, getContextPath(), getCSRFHeaders());
      case InstallerEventType.UNINSTALL_EXTENSION:
        return easyInstallerService.uninstallExtension(repoCode, extensionId, getContextPath(), getCSRFHeaders());
      default:
        return Promise.reject({
          message: 'Unknown event type',
        });
    }
  }

  function filterExtensions(extension: Extension): boolean {
    if (!filterValue || filterValue.length <= 3) {
      return true;
    }

    const lowerFilter = filterValue.toLowerCase();
    return (
      extension.name?.toLowerCase().includes(lowerFilter) ||
      extension.description?.toLowerCase().includes(lowerFilter) ||
      extension.tags?.some((tag: string) => tag.toLowerCase().includes(lowerFilter)) ||
      extension.authors?.some((author: string) => author.toLowerCase().includes(lowerFilter))
    );
  }

  function filterValueChanged(event: Event) {
    const input = event.target as HTMLInputElement;
    filterValue = input.value.toLowerCase();
  }
</script>

<ui5-input placeholder="Search an extension..." on:change={filterValueChanged}></ui5-input>
<ExtensionTable extensions={filteredExtensions} {repoCode} {busy} on:action={performAction} />
