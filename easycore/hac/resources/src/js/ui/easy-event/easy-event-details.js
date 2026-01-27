import { html, LitElement, render } from 'lit';
import EasyEventService from '../../services/event/easy-event-service';
import { DESIGN_BY_STATUS, TASK_NAME_MAPPING, COLOR_SCHEME_BY_STATUS, BADGE_ICON_BY_STATUS } from '../common/ui-enums';

class EasyEventDetails extends LitElement {
  createRenderRoot() {
    return this;
  }

  constructor() {
    super();
    this.easyEventService = new EasyEventService();
  }

  connectedCallback() {
    super.connectedCallback();
    document.addEventListener('open-easy-event-details', this.open.bind(this));
  }

  disconnectedCallback() {
    document.removeEventListener('open-easy-event-details', this.open.bind(this));
    super.disconnectedCallback();
  }

  static getContext() {
    return document.querySelector('#contextPathHolder')
      ?.getAttribute('data-contextPath');
  }

  render() {
    return html`
      <ui5-dialog id="event-details-dialog" draggable resizable>
        <div id="event-details-section"></div>
        <div slot="footer" class="dialog-footer">
          <div style="flex: 1;"></div>
          <ui5-button design="Transparent" id="with-bar-close" slot="endContent" icon="decline"
                      tooltip="Close" @click=${this.close}>Close
          </ui5-button>
        </div>
      </ui5-dialog>
    `;
  }

  close() {
    EasyEventDetails.getEventDetailsDialog().open = false;
  }

  async renderEventDetails(detailsElement, repo, ext) {
    let headerText;
    let eventState;
    const ctx = EasyEventDetails.getContext();
    const header = EasyEventDetails.getHeader();
    this.easyEventService.getEventDetails(repo, ext, ctx, header).then((data) => {
      render(this.#getDialogHtml(data), detailsElement);
      headerText = `Logs for latest event ('${data.eventId}') on Easy extension '${data.extensionId}'`;
      eventState = 'Information';
    }).catch((error) => {
      render(html`
        <div>${error}</div>`, detailsElement);
      headerText = 'Error';
      eventState = 'Error';
    }).finally(() => {
      const dialog = EasyEventDetails.getEventDetailsDialog();
      dialog.setAttribute('header-text', headerText);
      dialog.setAttribute('state', eventState);
    });
  }

  #getDialogHtml(eventLogJSONData) {
    const clusterLogs = eventLogJSONData.clusterLogData;
    return html`
      <ui5-panel width="100%" accessible-role="Complementary" header-text="Event Summary"
                 class="full-width">
        <ui5-table id="easy-event-table">
          <ui5-table-header-row slot="headerRow">
            <ui5-table-header-cell></ui5-table-header-cell>
            <ui5-table-header-cell></ui5-table-header-cell>
          </ui5-table-header-row>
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
          ${eventLogJSONData.repositoryRevision == null
            ? html``
            : html`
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
          ${eventLogJSONData.extensionVersion == null
            ? html``
            : html`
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
              <ui5-tag color-scheme="${COLOR_SCHEME_BY_STATUS[eventLogJSONData.status]}">
                <ui5-icon name="${BADGE_ICON_BY_STATUS[eventLogJSONData.status]}"
                          slot="icon"></ui5-icon>
                ${eventLogJSONData.status}
              </ui5-tag>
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
      <ui5-panel width="100%" accessible-role="Complementary"
                 header-text="Cluster Event Details By Node Type" class="full-width">
        ${this.formatEventDetailsFromLogs(clusterLogs)}
      </ui5-panel>
    `;
  }

  formatEventDetailsFromLogs(clusterLogs) {
    if (clusterLogs == null) {
      return html`
        <ui5-label wrapping-type="Normal">Preparing to process event....</ui5-label> `;
    }
    return html`
      <ui5-panel width="100%" accessible-role="Complementary"
                 header-text="Cluster Event Details By Node Type" className="full-width">
        <ui5-tabcontainer tab-layout="Inline" fixed>
          ${Object.keys(clusterLogs)
            .map((nodeType) => EasyEventDetails.getNodeTypeTab(nodeType, clusterLogs[nodeType]))}
        </ui5-tabcontainer>
      </ui5-panel>
    `;
  }

  static getNodeTypeTab(nodeType, clusterLogsByNodeType) {
    let nodeTypeStatus = 'SUCCESS';
    clusterLogsByNodeType.forEach((logsByNode) => {
      if (nodeTypeStatus !== 'FAILED') {
        nodeTypeStatus = logsByNode.status;
      }
    });
    return html`
      <ui5-tab text="${nodeType}" design="${DESIGN_BY_STATUS[nodeTypeStatus]}">
        <ui5-panel width="100%" accessible-role="Complementary"
                   header-text="Cluster Event Details By Node of type - ${nodeType}"
                   class="full-width">
          <ui5-tabcontainer tab-layout="Inline" fixed>
            ${clusterLogsByNodeType.map((logsByNode) => EasyEventDetails.getNodeTab(logsByNode))}
          </ui5-tabcontainer>
        </ui5-panel>
      </ui5-tab>
    `;
  }

  static renderLogs(logs) {
    if (logs == null) {
      return html`<p>Task is yet to start processing.</p>`;
    }
    return html`
      <code>
        ${logs.map(
          (statement) => html` ${statement}
          <br />`,
        )}
      </code>
    `;
  }

  static getNodeTab(clusterLogsByNode) {
    return html`
      <ui5-tab text="${clusterLogsByNode.nodeName}"
               design="${DESIGN_BY_STATUS[clusterLogsByNode.status]}">
        <ui5-table id="easy-local-event-table">
          <ui5-table-header-row slot="headerRow">
            <ui5-table-header-cell></ui5-table-header-cell>
            <ui5-table-header-cell></ui5-table-header-cell>
          </ui5-table-header-row>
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
              <ui5-tag color-scheme="${COLOR_SCHEME_BY_STATUS[clusterLogsByNode.status]}">
                <ui5-icon name="${BADGE_ICON_BY_STATUS[clusterLogsByNode.status]}"
                          slot="icon"></ui5-icon>
                ${clusterLogsByNode.status}
              </ui5-tag>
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
          ${Object.keys(clusterLogsByNode.taskLogs)
            .map(
              (task) => html`
                <ui5-tab
                  icon="activities"
                  additional-text="${clusterLogsByNode.taskLogs[task].duration == null ? '' : clusterLogsByNode.taskLogs[task].duration}"
                  text="${TASK_NAME_MAPPING[task]}"
                  design="${DESIGN_BY_STATUS[clusterLogsByNode.taskLogs[task].status]}"
                >${EasyEventDetails.renderLogs(clusterLogsByNode.taskLogs[task].logs)}
                </ui5-tab>
              `,
            )}
        </ui5-tabcontainer>
      </ui5-tab>
    `;
  }

  static getHeader() {
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')
      ?.getAttribute('content');
    const csrf = document.querySelector('meta[name="_csrf"]')
      ?.getAttribute('content');
    const h = new Headers();
    h.append(csrfHeader, csrf);
    return h;
  }

  static getEventDetailsDialog() {
    return document.getElementById('event-details-dialog');
  }

  open(event) {
    const eventDetail = event.detail;

    const eventDetailsDialog = EasyEventDetails.getEventDetailsDialog();
    if (eventDetailsDialog.open) {
      eventDetailsDialog.open = false;
    }
    const detailsSection = document.getElementById('event-details-section');
    while (detailsSection.lastElementChild) {
      detailsSection.removeChild(detailsSection.lastElementChild);
    }

    const detailsElement = document.createElement('div');
    detailsSection.appendChild(detailsElement);
    event.target.accessibilityAttributes = {
      hasPopup: 'dialog',
      controls: eventDetailsDialog.id,
    };

    this.renderEventDetails(detailsElement, eventDetail.repoCode, eventDetail.extensionId).then(() => eventDetailsDialog.open=true);
  }
}

customElements.define('easy-event-details', EasyEventDetails);
