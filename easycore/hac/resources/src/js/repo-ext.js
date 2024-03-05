/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

import { html, LitElement, render } from 'lit';
import '@ui5/webcomponents/dist/Input.js';
import '@ui5/webcomponents/dist/Table';
import '@ui5/webcomponents/dist/TableColumn';
import '@ui5/webcomponents/dist/TableRow';
import '@ui5/webcomponents/dist/TableCell';
import '@ui5/webcomponents/dist/Avatar';
import '@ui5/webcomponents/dist/Icon';
import '@ui5/webcomponents/dist/Label';
import '@ui5/webcomponents/dist/Badge';
import '@ui5/webcomponents-icons/dist/hint';
import '@ui5/webcomponents-icons/dist/add';
import '@ui5/webcomponents-icons/dist/search';
import '@ui5/webcomponents-icons/dist/delete';
import '@ui5/webcomponents-icons/dist/synchronize';
import '@ui5/webcomponents-icons/dist/message-success';
import '@ui5/webcomponents-icons/dist/message-error';
import '@ui5/webcomponents-icons/dist/activities';
import '@ui5/webcomponents-icons/dist/detail-view';
import '@ui5/webcomponents-icons/dist/status-positive';
import '@ui5/webcomponents-icons/dist/status-negative';
import '@ui5/webcomponents/dist/Button';
import '@ui5/webcomponents/dist/BusyIndicator';
import '@ui5/webcomponents/dist/ProgressIndicator';

const DESIGN_BY_STATUS = {
  CREATED: 'Default',
  SUCCESS: 'Positive',
  RUNNING: 'Information',
  WARNING: 'Attention',
  FAILED: 'Negative',
};
const PROGRESS_STYLE_BY_STATUS = { SUCCESS: 'Success', WARNING: 'Warning', RUNNING: 'Information', FAILED: 'Error' };
const TASK_NAME_MAPPING = {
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

const COLOR_SCHEME_BY_STATUS = { SUCCESS: 8, RUNNING: 5, FAILED: 4 };
const BADGE_ICON_BY_STATUS = { SUCCESS: 'accept', RUNNING: 'pending', FAILED: 'decline' };

export default class RepoExt extends LitElement {
  static get properties() {
    return {
      extensions: { type: Array },
      repoCode: { type: String },
      busy: { type: Boolean },
      filterValue: { type: String },
    };
  }

  constructor() {
    super();
    this.extensions = [];
    this.repoCode = '';
    this.busy = false;
    this.filterValue = '';
  }

  // eslint-disable-next-line class-methods-use-this
  getHeader() {
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
    const csrf = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const h = new Headers();
    h.append(csrfHeader, csrf);
    return h;
  }

  connectedCallback() {
    super.connectedCallback();
    let startTime = new Date();
    let interval = setInterval(() => {
      if (this.hasExtensionsWithRunningEvents()) {
        this.busy = true;
        this.getExtensions();
      }

      if (new Date() - startTime > 600000) {
        clearInterval(interval);
      }
    }, 5000);
  }

  hasExtensionsWithRunningEvents() {
    let extensionsWithRunningEvents = this.extensions.filter((extension) => {
      return extension.lastEventStatus === 'RUNNING';
    });
    return extensionsWithRunningEvents !== undefined && extensionsWithRunningEvents.length > 0;
  }

  getExtensions() {
    const ctx = document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    fetch(ctx + '/easyhac/repository/' + this.repoCode + '/extensions', {
      method: 'GET',
      headers: this.getHeader(),
    })
      .then(async (res) => {
        if (res.ok) {
          const data = await res.json();
          this.extensions = data || [];
          if (this.busy && !this.hasExtensionsWithRunningEvents()) {
            hac.global.notify('Event processed. Please refer to logs for more details.');
            this.busy = false;
          }
          console.debug(data);
        } else {
          const data = res.text();
          const error = data || res.status;
          hac.global.error(error);
        }
      })
      .catch((error) => {
        console.error(error);
        hac.global.error(error);
      });
  }

  closeDialog() {
    let logsDialog = document.getElementById('event-log-dialog-' + this.repoCode);
    logsDialog.close();
  }

  createRenderRoot() {
    return this;
  }

  renderTableHeader() {
    return html`
      <ui5-table-column slot="columns" style="width: 5rem">
        <span style="line-height: 1.4rem">Thumbnail</span>
      </ui5-table-column>

      <ui5-table-column slot="columns" min-width="375" popin-text="Name" demand-popin="">
        <span style="line-height: 1.4rem">Name</span>
      </ui5-table-column>

      <ui5-table-column slot="columns" style="max-width: 500px;" min-width="350" popin-text="Description" demand-popin="">
        <span style="line-height: 1.4rem">Description</span>
      </ui5-table-column>

      <ui5-table-column slot="columns" style="width: 250px;" popin-text="Version" demand-popin="">
        <span style="line-height: 1.4rem">Installed Version</span>
      </ui5-table-column>

      <ui5-table-column slot="columns" style="width: 165px;" popin-text="Actions" demand-popin="">
        <span style="line-height: 1.4rem">Actions</span>
      </ui5-table-column>

      <ui5-table-column slot="columns" style="width: 100px;">
        <span style="line-height: 1.4rem">Status</span>
      </ui5-table-column>
      <ui5-table-column slot="columns" style="width: 1rem">
        <span style="line-height: 1.4rem"></span>
      </ui5-table-column>
    `;
  }

  renderThumbnail(ext) {
    return html`
      <ui5-avatar shape="Square">
        <img src="${ext.thumbnail}" alt="extension icon" />
      </ui5-avatar>
    `;
  }

  renderName(ext) {
    return html`
      <ui5-label>${ext.name}</ui5-label>
      ${ext.orphaned ? html` <ui5-badge color-scheme="1">Orphaned</ui5-badge>` : ''}
    `;
  }

  renderDescription(ext) {
    return html` <ui5-label>${ext.description}</ui5-label> `;
  }

  renderVersion(ext) {
    return html` <ui5-label> ${ext.localRepo ? 'Local' : ext.installed ? ext.version.installed + '@' + ext.revision.installed : '-'} </ui5-label> `;
  }

  renderInstallButton(ext) {
    return html`
      <ui5-button
        icon="${ext.installed && ext.localRepo ? 'synchronize' : 'add'}"
        style="margin-right: 10px;"
        class="easy-buttons-margin"
        tooltip="${ext.installed && ext.localRepo ? 'Reload latest' : `Install version ${ext.version.available}@${ext.revision.available}`}"
        @click=${ext.installed ? this.performAction : this.openInstallDialog}
        accessible-name-ref="lblInstall"
        .disabled=${ext.orphaned || (!ext.localRepo && ext.revision.installed === ext.revision.available)}
        design="${ext.installed ? 'Emphasized' : 'Positive'}"
        data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/install"
        data-install-configuration="${ext.installConfiguration}"
      >
      </ui5-button>
    `;
  }

  renderReInstallButton(ext) {
    return html`
      <ui5-button
        icon="synchronize"
        style="margin-right: 10px;"
        class="easy-buttons-margin"
        tooltip="Reinstall"
        .disabled=${!ext.installed}
        @click=${this.performAction}
        accessible-name-ref="lblRedeploy"
        design="Emphasized"
        data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/reinstall"
      >
      </ui5-button>
    `;
  }

  renderUnInstallButton(ext) {
    return html`
      <ui5-button
        icon="delete"
        style="margin-right: 10px;"
        class="easy-buttons-margin"
        tooltip="Uninstall"
        design="Negative"
        .disabled=${!ext.installed}
        @click=${this.performAction}
        accessible-name-ref="lblUninstall"
        data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/uninstall"
      >
      </ui5-button>
    `;
  }

  renderActions(ext) {
    return html`
      <ui5-busy-indicator id="busy-container" .active=${this.busy} size="Large">
        ${this.renderInstallButton(ext)} ${ext.localRepo ? '' : this.renderReInstallButton(ext)} ${this.renderUnInstallButton(ext)}
      </ui5-busy-indicator>
    `;
  }

  renderEventStatus(ext) {
    if (ext.lastEventStatus) {
      return html` <ui5-progress-indicator
        id="extension-progress-indicator-${this.repoCode}-${ext.id}"
        value="${ext.progressPercentage}"
        style="width: 70px; margin-right: 10px;"
        value-state="${PROGRESS_STYLE_BY_STATUS[ext.lastEventStatus]}"
      >
      </ui5-progress-indicator>`;
    } else {
      return html``;
    }
  }

  renderLogsButton(ext) {
    if (ext.lastEventStatus) {
      return html` <ui5-button
        id="extension-status-button-${this.repoCode}-${ext.id}"
        icon="search"
        style="height: 20px;"
        class="easy-buttons-margin"
        tooltip="${ext.lastEventStatus}. Click for details."
        design="${DESIGN_BY_STATUS[ext.lastEventStatus]}"
        icon-only=""
        @click=${this.getLogs}
        accessible-name-ref="lblEventLogs"
        data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/logs"
      >
      </ui5-button>`;
    } else {
      return html``;
    }
  }

  render() {
    return html`
      <ui5-input placeholder="Search an extension..." @change=${this.filterValueChanged}></ui5-input>
      <ui5-table class="ext-table" no-data-text="No Data" growing="Scroll" sticky-column-header>
        ${this.renderTableHeader()}
        ${this.extensions.filter(this.filterExtensions, this).map(
          (ext) => html` <ui5-table-row ui5-table-row>
            <ui5-table-cell>${this.renderThumbnail(ext)}</ui5-table-cell>
            <ui5-table-cell>${this.renderName(ext)}</ui5-table-cell>
            <ui5-table-cell>${this.renderDescription(ext)}</ui5-table-cell>
            <ui5-table-cell>${this.renderVersion(ext)}</ui5-table-cell>
            <ui5-table-cell>${this.renderActions(ext)}</ui5-table-cell>
            <ui5-table-cell>${this.renderEventStatus(ext)}</ui5-table-cell>
            <ui5-table-cell>${this.renderLogsButton(ext)}</ui5-table-cell>
          </ui5-table-row>`
        )}
      </ui5-table>
      <ui5-dialog id="event-log-dialog-${this.repoCode}" draggable resizable>
        <div id="event-log-dialog-logs-section-${this.repoCode}"></div>
        <div slot="footer" class="dialog-footer">
          <div style="flex: 1;"></div>
          <ui5-button design="Transparent" id="with-bar-close" slot="endContent" icon="decline" tooltip="Close" @click=${this.closeDialog}>Close </ui5-button>
        </div>
      </ui5-dialog>
    `;
  }

  performAction(event) {
    const ctx = document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    this.busy = true;
    const button = event.target;
    const actionUrl = button.getAttribute('data-url');
    const requestBody = button.getAttribute('data-configuration');

    fetch(ctx + actionUrl, {
      method: 'POST',
      headers: this.getHeader(),
      body: requestBody,
    })
      .then(async (res) => {
        const data = await res.text();
        if (res.ok) {
          this.getExtensions();
          hac.global.notify(data);
        } else {
          this.busy = false;
          const error = data || res.status;
          hac.global.error(error);
        }
      })
      .catch((error) => {
        this.busy = false;
        console.log(error);
        hac.global.error('Error in communication with server.');
      });
  }

  getLogs(event) {
    const ctx = document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    const button = event.target;
    const actionUrl = button.getAttribute('data-url');
    let logsDialog = document.getElementById('event-log-dialog-' + this.repoCode);
    if (logsDialog.isOpen()) {
      logsDialog.close();
    }
    let logsSection = document.getElementById('event-log-dialog-logs-section-' + this.repoCode);
    while (logsSection.lastElementChild) {
      logsSection.removeChild(logsSection.lastElementChild);
    }
    const logsDiv = document.createElement('div');
    button.accessibilityAttributes = {
      hasPopup: 'dialog',
      controls: logsDialog.id,
    };

    fetch(ctx + actionUrl, {
      method: 'GET',
      headers: this.getHeader(),
    })
      .then(async (res) => {
        if (res.ok) {
          const data = await res.json();
          render(this.formatLogs(data), logsDiv);
          logsDialog.setAttribute('header-text', 'Logs for latest event (' + data.eventId + ") on Easy extension '" + data.extensionId + "'");
          logsDialog.setAttribute('state', 'Information');
        } else if (res.status === 404) {
          logsDialog.setAttribute('header-text', 'No events');
          logsDialog.setAttribute('state', 'Warning');
          logsDiv.innerText = 'No recent events found.';
        } else {
          logsDialog.setAttribute('header-text', 'Error');
          logsDialog.setAttribute('state', 'Error');
          const data = await res.text();
          logsDiv.innerText = data || res.status;
        }
        return Promise.resolve();
      })
      .catch((error) => {
        logsDiv.innerText = 'Error occurred while retrieving the event logs';
        logsDialog.setAttribute('header-text', 'Error');
        logsDialog.setAttribute('state', 'Error');
        return Promise.reject(error);
      })
      .finally(() => {
        logsSection.appendChild(logsDiv);
        logsDialog.show();
      });
  }

  openInstallDialog(event) {
    const button = event.target;
    const installConfiguration = button.getAttribute('data-install-configuration');

    if (installConfiguration) {
      const actionUrl = button.getAttribute('data-url');
      document.dispatchEvent(
        new CustomEvent('easy-installwizard-open', {
          detail: {
            extensions: this.extensions,
            repoCode: this.repoCode,
            actionUrl: actionUrl,
            action: this.performAction,
            bind: this,
          },
        })
      );
    } else {
      this.performAction(event);
    }
  }

  formatLogs(eventLogJSONData) {
    const clusterLogs = eventLogJSONData.clusterLogData;
    return html`
      <ui5-panel width="100%" accessible-role="Complementary" header-text="Event Summary" class="full-width">
        <ui5-table id="easy-event-table">
          <ui5-table-column slot="columns"></ui5-table-column>
          <ui5-table-column slot="columns"></ui5-table-column>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Event Id</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.eventId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Repository</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.repository}</span></ui5-table-cell>
          </ui5-table-row>
          ${null == eventLogJSONData.repositoryRevision
            ? html``
            : html` <ui5-table-row>
                <ui5-table-cell
                  ><span><b>Repository Revision</b></span></ui5-table-cell
                >
                <ui5-table-cell><span>${eventLogJSONData.repositoryRevision}</span></ui5-table-cell>
              </ui5-table-row>`}
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Extension</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.extensionId}</span></ui5-table-cell>
          </ui5-table-row>
          ${null == eventLogJSONData.extensionVersion
            ? html``
            : html` <ui5-table-row>
                <ui5-table-cell
                  ><span><b>Extension Version</b></span></ui5-table-cell
                >
                <ui5-table-cell><span>${eventLogJSONData.extensionVersion}</span></ui5-table-cell>
              </ui5-table-row>`}
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Type of Event</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.type}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Status</b></span></ui5-table-cell
            >
            <ui5-table-cell>
              <ui5-badge color-scheme="${COLOR_SCHEME_BY_STATUS[eventLogJSONData.status]}">
                <ui5-icon name="${BADGE_ICON_BY_STATUS[eventLogJSONData.status]}" slot="icon"></ui5-icon>
                ${eventLogJSONData.status}
              </ui5-badge>
            </ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Start Time</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.startedAt}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>End Time</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.finishedAt}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>User Id</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.userId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Master Node Id</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.masterNodeId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Master Node Type</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${eventLogJSONData.masterNodeType}</span></ui5-table-cell>
          </ui5-table-row>
        </ui5-table>
      </ui5-panel>
      <ui5-panel width="100%" accessible-role="Complementary" header-text="Cluster Event Details By Node Type" class="full-width">
        ${this.formatEventDetailsFromLogs(clusterLogs)}
      </ui5-panel>
    `;
  }

  formatEventDetailsFromLogs(clusterLogs) {
    if (null == clusterLogs) {
      return html` <ui5-label wrapping-type="Normal">Preparing to process event....</ui5-label> `;
    } else {
      return html`
        <ui5-panel width="100%" accessible-role="Complementary" header-text="Cluster Event Details By Node Type" className="full-width">
          <ui5-tabcontainer tab-layout="Inline" fixed>
            ${Object.keys(clusterLogs).map((nodeType) => this.getNodeTypeTab(nodeType, clusterLogs[nodeType]))}
          </ui5-tabcontainer>
        </ui5-panel>
      `;
    }
  }

  getNodeTypeTab(nodeType, clusterLogsByNodeType) {
    let nodeTypeStatus = 'SUCCESS';
    clusterLogsByNodeType.map((logsByNode) => {
      if (nodeTypeStatus !== 'FAILED') {
        nodeTypeStatus = logsByNode.status;
      }
    });
    return html`
      <ui5-tab text="${nodeType}" design="${DESIGN_BY_STATUS[nodeTypeStatus]}">
        <ui5-panel width="100%" accessible-role="Complementary" header-text="Cluster Event Details By Node of type - ${nodeType}" class="full-width">
          <ui5-tabcontainer tab-layout="Inline" fixed> ${clusterLogsByNodeType.map((logsByNode) => this.getNodeTab(logsByNode))} </ui5-tabcontainer>
        </ui5-panel>
      </ui5-tab>
    `;
  }

  renderLogs(logs) {
    if (null == logs) {
      return html`<p>Task is yet to start processing.</p>`;
    } else {
      return html`
        <code>
          ${logs.map(
            (statement) => html` ${statement}
              <br />`
          )}
        </code>
      `;
    }
  }

  getNodeTab(clusterLogsByNode) {
    return html`
      <ui5-tab text="${clusterLogsByNode.nodeName}" design="${DESIGN_BY_STATUS[clusterLogsByNode.status]}">
        <ui5-table id="easy-local-event-table">
          <ui5-table-column slot="columns"></ui5-table-column>
          <ui5-table-column slot="columns"></ui5-table-column>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Local Event Id</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${clusterLogsByNode.localEventId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Node Id</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${clusterLogsByNode.nodeId}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Node Type</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${clusterLogsByNode.nodeType}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Node Name</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${clusterLogsByNode.nodeName}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Status</b></span></ui5-table-cell
            >
            <ui5-table-cell>
              <ui5-badge color-scheme="${COLOR_SCHEME_BY_STATUS[clusterLogsByNode.status]}">
                <ui5-icon name="${BADGE_ICON_BY_STATUS[clusterLogsByNode.status]}" slot="icon"></ui5-icon>
                ${clusterLogsByNode.status}
              </ui5-badge>
            </ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>Start Time</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${clusterLogsByNode.startedAt}</span></ui5-table-cell>
          </ui5-table-row>
          <ui5-table-row>
            <ui5-table-cell
              ><span><b>End Time</b></span></ui5-table-cell
            >
            <ui5-table-cell><span>${clusterLogsByNode.finishedAt}</span></ui5-table-cell>
          </ui5-table-row>
        </ui5-table>
        <ui5-tabcontainer tab-layout="Inline" fixed>
          ${Object.keys(clusterLogsByNode.taskLogs).map(
            (task) =>
              html`
                <ui5-tab
                  icon="activities"
                  additional-text="${null == clusterLogsByNode.taskLogs[task].duration ? '' : clusterLogsByNode.taskLogs[task].duration}"
                  text="${TASK_NAME_MAPPING[task]}"
                  design="${DESIGN_BY_STATUS[clusterLogsByNode.taskLogs[task].status]}"
                  >${this.renderLogs(clusterLogsByNode.taskLogs[task].logs)}
                </ui5-tab>
              `
          )}
        </ui5-tabcontainer>
      </ui5-tab>
    `;
  }

  filterExtensions(extension) {
    let includeExtension = true;
    if (this.filterValue != null && this.filterValue.length > 3) {
      includeExtension =
        extension.name?.toLowerCase().includes(this.filterValue) ||
        extension.description?.toLowerCase().includes(this.filterValue) ||
        extension.tags?.some((tag) => tag.toLowerCase().includes(this.filterValue)) ||
        extension.authors?.some((tag) => tag.toLowerCase().includes(this.filterValue));
    }
    return includeExtension;
  }

  filterValueChanged(newFilterValue) {
    this.filterValue = newFilterValue.target.value.toLowerCase();
  }
}

customElements.define('repo-ext', RepoExt);
