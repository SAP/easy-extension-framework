<svelte:options customElement="easy-event-details" />

<script lang="ts">
  /*
   * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
   */
  import { onMount, onDestroy } from 'svelte';
  import EasyEventService from '../../services/event/easy-event-service';
  import { getCSRFHeaders, getContextPath } from '../../utils/http-utils';
  import { handleApiError } from '../../utils/error-utils';
  import { createLogger } from '../../utils/logger-utils';
  import { DESIGN_BY_STATUS, TASK_NAME_MAPPING, COLOR_SCHEME_BY_STATUS, BADGE_ICON_BY_STATUS } from '../common/ui-enums';

  // Import UI5 Web Components
  import '@ui5/webcomponents/dist/Dialog.js';
  import '@ui5/webcomponents/dist/Button';
  import '@ui5/webcomponents/dist/Panel';
  import '@ui5/webcomponents/dist/Table';
  import '@ui5/webcomponents/dist/TableRow';
  import '@ui5/webcomponents/dist/TableCell';
  import '@ui5/webcomponents/dist/TableHeaderRow';
  import '@ui5/webcomponents/dist/TableHeaderCell';
  import '@ui5/webcomponents/dist/TabContainer';
  import '@ui5/webcomponents/dist/Tab';
  import '@ui5/webcomponents/dist/Tag';
  import '@ui5/webcomponents/dist/Icon';
  import '@ui5/webcomponents/dist/Label';
  import '@ui5/webcomponents-icons/dist/decline';
  import '@ui5/webcomponents-icons/dist/activities';

  const easyEventService = new EasyEventService();
  const logger = createLogger('EasyEventDetails');

  let eventData: any = null;
  let headerText = '';
  let eventState = 'Information';
  let isLoading = false;
  let dialogElement: any = null; // Keep reference to dialog
  let isOpen = false; // Control dialog open state

  onMount(() => {
    document.addEventListener('open-easy-event-details', handleOpen);
  });

  onDestroy(() => {
    document.removeEventListener('open-easy-event-details', handleOpen);
  });

  async function handleOpen(event: Event) {
    const customEvent = event as CustomEvent;
    const eventDetail = customEvent.detail;

    logger.debug('Received open-easy-event-details event', eventDetail);

    isLoading = true;
    isOpen = true; // Open the dialog immediately

    logger.debug('Dialog element:', dialogElement);

    try {
      const data = await easyEventService.getEventDetails(eventDetail.repoCode, eventDetail.extensionId, getContextPath(), getCSRFHeaders());
      logger.debug('Event data received:', data);
      eventData = data;
      headerText = `Logs for latest event ('${data.eventId}') on Easy extension '${data.extensionId}'`;
      eventState = 'Information';
    } catch (error: any) {
      eventData = null;
      headerText = 'Error';
      eventState = 'Error';
      handleApiError(error, 'EasyEventDetails', 'Failed to load event details');
    } finally {
      isLoading = false;
    }
  }

  function close() {
    isOpen = false;
  }

  function getNodeTypeStatus(clusterLogsByNodeType: any[]): string {
    let nodeTypeStatus = 'SUCCESS';
    clusterLogsByNodeType.forEach((logsByNode) => {
      if (nodeTypeStatus !== 'FAILED') {
        nodeTypeStatus = logsByNode.status;
      }
    });
    return nodeTypeStatus;
  }
</script>

<ui5-dialog id="event-details-dialog" bind:this={dialogElement} open={isOpen} header-text={headerText} state={eventState} draggable resizable>
  <div id="event-details-section">
    {#if isLoading}
      <div>Loading...</div>
    {:else if eventData}
      <ui5-panel width="100%" accessible-role="Complementary" header-text="Event Summary" class="full-width">
        <ui5-table id="easy-event-table">
          <ui5-table-header-row slot="headerRow">
            <ui5-table-header-cell></ui5-table-header-cell>
            <ui5-table-header-cell></ui5-table-header-cell>
          </ui5-table-header-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>Event Id</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.eventId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>Repository</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.repository}</span></ui5-table-cell>
          </ui5-table-row>
          {#if eventData.repositoryRevision}
            <ui5-table-row>
              <ui5-table-cell><span><b>Repository Revision</b></span></ui5-table-cell>
              <ui5-table-cell><span>{eventData.repositoryRevision}</span></ui5-table-cell>
            </ui5-table-row>
          {/if}
          <ui5-table-row>
            <ui5-table-cell><span><b>Extension</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.extensionId}</span></ui5-table-cell>
          </ui5-table-row>
          {#if eventData.extensionVersion}
            <ui5-table-row>
              <ui5-table-cell><span><b>Extension Version</b></span></ui5-table-cell>
              <ui5-table-cell><span>{eventData.extensionVersion}</span></ui5-table-cell>
            </ui5-table-row>
          {/if}
          <ui5-table-row>
            <ui5-table-cell><span><b>Type of Event</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.type}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>Status</b></span></ui5-table-cell>
            <ui5-table-cell>
              <ui5-tag color-scheme={COLOR_SCHEME_BY_STATUS[eventData.status]}>
                <ui5-icon name={BADGE_ICON_BY_STATUS[eventData.status]} slot="icon"></ui5-icon>
                {eventData.status}
              </ui5-tag>
            </ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>Start Time</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.startedAt}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>End Time</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.finishedAt}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>User Id</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.userId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>Master Node Id</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.masterNodeId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell><span><b>Master Node Type</b></span></ui5-table-cell>
            <ui5-table-cell><span>{eventData.masterNodeType}</span></ui5-table-cell>
          </ui5-table-row>
        </ui5-table>
      </ui5-panel>

      <ui5-panel width="100%" accessible-role="Complementary" header-text="Cluster Event Details By Node Type" class="full-width">
        {#if eventData.clusterLogData == null}
          <ui5-label wrapping-type="Normal">Preparing to process event....</ui5-label>
        {:else}
          <ui5-tabcontainer tab-layout="Inline" fixed>
            {#each Object.keys(eventData.clusterLogData) as nodeType}
              {@const clusterLogsByNodeType = eventData.clusterLogData[nodeType]}
              {@const nodeTypeStatus = getNodeTypeStatus(clusterLogsByNodeType)}
              <ui5-tab text={nodeType} design={DESIGN_BY_STATUS[nodeTypeStatus]}>
                <ui5-panel width="100%" accessible-role="Complementary" header-text="Cluster Event Details By Node of type - {nodeType}" class="full-width">
                  <ui5-tabcontainer tab-layout="Inline" fixed>
                    {#each clusterLogsByNodeType as logsByNode}
                      <ui5-tab text={logsByNode.nodeName} design={DESIGN_BY_STATUS[logsByNode.status]}>
                        <ui5-table id="easy-local-event-table">
                          <ui5-table-header-row slot="headerRow">
                            <ui5-table-header-cell></ui5-table-header-cell>
                            <ui5-table-header-cell></ui5-table-header-cell>
                          </ui5-table-header-row>
                          <ui5-table-row>
                            <ui5-table-cell><span><b>Local Event Id</b></span></ui5-table-cell>
                            <ui5-table-cell><span>{logsByNode.localEventId}</span></ui5-table-cell>
                          </ui5-table-row>
                          <ui5-table-row>
                            <ui5-table-cell><span><b>Node Id</b></span></ui5-table-cell>
                            <ui5-table-cell><span>{logsByNode.nodeId}</span></ui5-table-cell>
                          </ui5-table-row>
                          <ui5-table-row>
                            <ui5-table-cell><span><b>Node Type</b></span></ui5-table-cell>
                            <ui5-table-cell><span>{logsByNode.nodeType}</span></ui5-table-cell>
                          </ui5-table-row>
                          <ui5-table-row>
                            <ui5-table-cell><span><b>Node Name</b></span></ui5-table-cell>
                            <ui5-table-cell><span>{logsByNode.nodeName}</span></ui5-table-cell>
                          </ui5-table-row>
                          <ui5-table-row>
                            <ui5-table-cell><span><b>Status</b></span></ui5-table-cell>
                            <ui5-table-cell>
                              <ui5-tag color-scheme={COLOR_SCHEME_BY_STATUS[logsByNode.status]}>
                                <ui5-icon name={BADGE_ICON_BY_STATUS[logsByNode.status]} slot="icon"></ui5-icon>
                                {logsByNode.status}
                              </ui5-tag>
                            </ui5-table-cell>
                          </ui5-table-row>
                          <ui5-table-row>
                            <ui5-table-cell><span><b>Start Time</b></span></ui5-table-cell>
                            <ui5-table-cell><span>{logsByNode.startedAt}</span></ui5-table-cell>
                          </ui5-table-row>
                          <ui5-table-row>
                            <ui5-table-cell><span><b>End Time</b></span></ui5-table-cell>
                            <ui5-table-cell><span>{logsByNode.finishedAt}</span></ui5-table-cell>
                          </ui5-table-row>
                        </ui5-table>
                        <ui5-tabcontainer tab-layout="Inline" fixed>
                          {#each Object.keys(logsByNode.taskLogs) as task}
                            {@const taskLog = logsByNode.taskLogs[task]}
                            <ui5-tab
                              icon="activities"
                              additional-text={taskLog.duration || ''}
                              text={TASK_NAME_MAPPING[task]}
                              design={DESIGN_BY_STATUS[taskLog.status]}
                            >
                              {#if taskLog.logs == null}
                                <p>Task is yet to start processing.</p>
                              {:else}
                                <code>
                                  {#each taskLog.logs as statement}
                                    {statement}<br />
                                  {/each}
                                </code>
                              {/if}
                            </ui5-tab>
                          {/each}
                        </ui5-tabcontainer>
                      </ui5-tab>
                    {/each}
                  </ui5-tabcontainer>
                </ui5-panel>
              </ui5-tab>
            {/each}
          </ui5-tabcontainer>
        {/if}
      </ui5-panel>
    {:else}
      <div>Error loading event details</div>
    {/if}
  </div>
  <div slot="footer" class="dialog-footer">
    <div class="easy-dialog-flex-spacer"></div>
    <ui5-button
      role="button"
      tabindex="0"
      design="Transparent"
      id="with-bar-close"
      slot="endContent"
      icon="decline"
      tooltip="Close"
      on:click={close}
      on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && close()}
    >
      Close
    </ui5-button>
  </div>
</ui5-dialog>
