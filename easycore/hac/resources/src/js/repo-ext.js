/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

import { html, LitElement, render } from 'lit';
import '@ui5/webcomponents/dist/Table';
import '@ui5/webcomponents/dist/TableColumn';
import '@ui5/webcomponents/dist/TableRow';
import '@ui5/webcomponents/dist/TableCell';
import '@ui5/webcomponents/dist/Avatar';
import '@ui5/webcomponents/dist/Icon';
import '@ui5/webcomponents/dist/Label';
import '@ui5/webcomponents/dist/Badge';
import '@ui5/webcomponents-icons/dist/add';
import '@ui5/webcomponents-icons/dist/delete';
import '@ui5/webcomponents-icons/dist/synchronize';
import '@ui5/webcomponents-icons/dist/message-success';
import '@ui5/webcomponents-icons/dist/message-error';
import '@ui5/webcomponents-icons/dist/activities';
import '@ui5/webcomponents/dist/Button';
import '@ui5/webcomponents/dist/BusyIndicator';
import '@ui5/webcomponents/dist/Dialog';
import '@ui5/webcomponents/dist/Panel';
import '@ui5/webcomponents/dist/TabContainer';
import '@ui5/webcomponents/dist/Tab';

const TASK_NAME_MAPPING = {
  GENERIC: 'Generic',
  UPDATEREPOSITORY: 'Update Repository',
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

const designByStatus = { SUCCESS: 'Positive', RUNNING: 'Information', FAILED: 'Negative' };
const colorSchemeByStatus = { SUCCESS: 8, RUNNING: 5, FAILED: 4 };
const badgeIconByStatus = { SUCCESS: 'accept', RUNNING: 'pending', FAILED: 'decline' };
export default class RepoExt extends LitElement {
  static get properties() {
    return {
      extensions: { type: Array },
      repoCode: { type: String },
      busy: { type: Boolean },
    };
  }

  constructor() {
    super();
    this.extensions = [];
    this.repoCode = '';
    this.busy = false;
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
    this.getExtensions();
  }

  async getExtensions() {
    const ctx = document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    fetch(ctx + '/easyhac/repository/' + this.repoCode + '/extensions', {
      method: 'GET',
      headers: this.getHeader(),
    })
      .then(async (res) => {
        if (res.ok) {
          const data = await res.json();
          this.extensions = data || [];
          console.debug(data);
          return Promise.resolve();
        }
        const data = res.text();
        const error = data || res.status;
        return Promise.reject(error);
      })
      .catch((error) => {
        console.error(error);
        return Promise.reject(error);
      });
  }

  buttonClick(event) {
    const ctx = document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    this.busy = true;
    const button = event.target;
    const actionUrl = button.getAttribute('data-url');
    fetch(ctx + actionUrl, {
      method: 'POST',
      headers: this.getHeader(),
    })
      .then(async (res) => {
        const data = await res.text();
        if (res.ok) {
          this.busy = false;
          hac.global.notify(data);
        } else {
          this.busy = false;
          const error = data || res.status;
          hac.global.error(error);
        }
        return this.getExtensions();
      })
      .catch((error) => {
        this.busy = false;
        hac.global.error('Error in communication with server.');
        return Promise.reject(error);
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

  getDesignByStatus(statusString) {}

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
          ${null == eventLogJSONData.repositoryRevision ? html`` : html`
            <ui5-table-row>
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
          ${null == eventLogJSONData.extensionVersion ? html`` : html`
            <ui5-table-row>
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
              <ui5-badge color-scheme="${colorSchemeByStatus[eventLogJSONData.status]}">
                <ui5-icon name="${badgeIconByStatus[eventLogJSONData.status]}" slot="icon"></ui5-icon>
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
      <ui5-panel width="100%" accessible-role="Complementary" header-text="Node-wise Event Details" class="full-width">
        <ui5-tabcontainer tab-layout="Inline" fixed>
          ${Object.keys(clusterLogs).map(
              (localEvent) =>
                  html`
                    <ui5-tab text="${localEvent}" design="${designByStatus[clusterLogs[localEvent].status]}">
                      <ui5-table id="easy-local-event-table">
                        <ui5-table-column slot="columns"></ui5-table-column>
                        <ui5-table-column slot="columns"></ui5-table-column>
                        <ui5-table-row>
                          <ui5-table-cell
                          ><span><b>Local Event Id</b></span></ui5-table-cell
                          >
                          <ui5-table-cell><span>${clusterLogs[localEvent].localEventId}</span></ui5-table-cell>
                        </ui5-table-row>
                        <ui5-table-row>
                          <ui5-table-cell
                          ><span><b>Node Id</b></span></ui5-table-cell
                          >
                          <ui5-table-cell><span>${clusterLogs[localEvent].nodeId}</span></ui5-table-cell>
                        </ui5-table-row>
                        <ui5-table-row>
                          <ui5-table-cell
                          ><span><b>Node Type</b></span></ui5-table-cell
                          >
                          <ui5-table-cell><span>${clusterLogs[localEvent].nodeType}</span></ui5-table-cell>
                        </ui5-table-row>
                        <ui5-table-row>
                          <ui5-table-cell
                          ><span><b>Status</b></span></ui5-table-cell
                          >
                          <ui5-table-cell>
                            <ui5-badge color-scheme="${colorSchemeByStatus[clusterLogs[localEvent].status]}">
                              <ui5-icon name="${badgeIconByStatus[clusterLogs[localEvent].status]}"
                                        slot="icon"></ui5-icon>
                              ${clusterLogs[localEvent].status}
                            </ui5-badge>
                          </ui5-table-cell>
                        </ui5-table-row>
                        <ui5-table-row>
                          <ui5-table-cell
                          ><span><b>Start Time</b></span></ui5-table-cell
                          >
                          <ui5-table-cell><span>${clusterLogs[localEvent].startedAt}</span></ui5-table-cell>
                        </ui5-table-row>
                        <ui5-table-row>
                          <ui5-table-cell
                          ><span><b>End Time</b></span></ui5-table-cell
                          >
                          <ui5-table-cell><span>${clusterLogs[localEvent].finishedAt}</span></ui5-table-cell>
                        </ui5-table-row>
                      </ui5-table>
                      <ui5-tabcontainer tab-layout="Inline" fixed>
                        ${Object.keys(clusterLogs[localEvent].taskLogs).map(
                            (task) =>
                                html`
                                  <ui5-tab
                                      icon="activities"
                                      additional-text="${clusterLogs[localEvent].taskLogs[task].duration}"
                                      text="${TASK_NAME_MAPPING[task]}"
                                      design="${designByStatus[clusterLogs[localEvent].taskLogs[task].status]}"
                                  >
                                    <code>
                                      ${clusterLogs[localEvent].taskLogs[task].logs.map(
                                          (statement) => html` ${statement}
                                          <br/>`
                                      )}
                                    </code>
                                  </ui5-tab>
                                `
                        )}
                      </ui5-tabcontainer>
                    </ui5-tab>
                  `
          )}
        </ui5-tabcontainer>
      </ui5-panel>
    `;
  }

  closeDialog() {
    let logsDialog = document.getElementById('event-log-dialog-' + this.repoCode);
    logsDialog.close();
  }

  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <ui5-table class="ext-table" no-data-text="No Data" growing="Scroll" sticky-column-header>
        <ui5-table-column slot="columns" style="width: 5rem">
          <span style="line-height: 1.4rem">Thumbnail</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" style="width: 12rem">
          <span style="line-height: 1.4rem">Name</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" style="max-width: 600px" popin-text="Description" demand-popin>
          <span style="line-height: 1.4rem">Description</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" min-width="600" popin-text="Version" demand-popin>
          <span style="line-height: 1.4rem">Installed Version</span>
        </ui5-table-column>

        <ui5-table-column slot="columns">
          <span style="line-height: 1.4rem">Actions</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" style="width: 5rem">
          <span style="line-height: 1.4rem">Status</span>
        </ui5-table-column>

        ${this.extensions.map(
          (ext) => html` <ui5-table-row>
            <ui5-table-cell>
              <ui5-avatar shape="Square">
                <img src="${ext.thumbnail}" alt="extension icon" />
              </ui5-avatar>
            </ui5-table-cell>
            <ui5-table-cell>
              <ui5-label>${ext.name}</ui5-label>
              ${ext.orphaned ? html` <ui5-badge color-scheme="1">Orphaned</ui5-badge>` : ''}
            </ui5-table-cell>
            <ui5-table-cell>${ext.description}</ui5-table-cell>
            <ui5-table-cell> ${ext.installed ? ext.version.installed + '@' + ext.revision.installed : '-'} </ui5-table-cell>
            <ui5-table-cell>
              <ui5-busy-indicator id="busy-container" .active=${this.busy} size="Large">
                <ui5-button
                  icon="add"
                  class="easy-buttons-margin"
                  tooltip="Install version ${ext.version.available}@${ext.revision.available}"
                  @click=${this.buttonClick}
                  accessible-name-ref="lblInstall"
                  .disabled=${ext.orphaned || ext.revision.installed === ext.revision.available}
                  design="${ext.installed ? 'Emphasized' : 'Positive'}"
                  data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/install"
                ></ui5-button>
                <ui5-button
                  icon="synchronize"
                  class="easy-buttons-margin"
                  tooltip="Reinstall"
                  .disabled=${!ext.installed}
                  @click=${this.buttonClick}
                  accessible-name-ref="lblRedeploy"
                  design="Emphasized"
                  data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/reinstall"
                ></ui5-button>
                <ui5-button
                  icon="delete"
                  class="easy-buttons-margin"
                  tooltip="Uninstall"
                  design="Negative"
                  .disabled=${!ext.installed}
                  @click=${this.buttonClick}
                  accessible-name-ref="lblUninstall"
                  data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/uninstall"
                ></ui5-button>
              </ui5-busy-indicator>
            </ui5-table-cell>
            <ui5-table-cell>
              ${ext.lastEventStatus != null
                ? html` <ui5-busy-indicator id="busy-container" .active="false" size="Large">
                    <ui5-button
                      icon="activities"
                      class="easy-buttons-margin"
                      tooltip="${ext.lastEventStatus}. Click for details."
                      design="${designByStatus[ext.lastEventStatus]}"
                      @click=${this.getLogs}
                      accessible-name-ref="lblEventLogs"
                      data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/logs"
                    ></ui5-button>
                  </ui5-busy-indicator>`
                : html``}
            </ui5-table-cell>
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
}

customElements.define('repo-ext', RepoExt);
