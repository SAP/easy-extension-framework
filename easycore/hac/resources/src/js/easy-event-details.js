import {html, LitElement, render} from 'lit';

const DESIGN_BY_STATUS = {
    CREATED: 'Default',
    SUCCESS: 'Positive',
    RUNNING: 'Information',
    WARNING: 'Attention',
    FAILED: 'Negative',
};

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

const COLOR_SCHEME_BY_STATUS = {SUCCESS: 8, RUNNING: 5, FAILED: 4};
const BADGE_ICON_BY_STATUS = {SUCCESS: 'accept', RUNNING: 'pending', FAILED: 'decline'};

export default class EasyEventDetails extends LitElement {
    createRenderRoot() {
        return this;
    }

    constructor() {
        super();
    }

    connectedCallback() {
        super.connectedCallback();
        document.addEventListener('open-easy-event-details', this.open.bind(this));
    }

    disconnectedCallback() {
        document.removeEventListener('open-easy-event-details', this.open.bind(this));
        super.disconnectedCallback();
    }

    getContext() {
        return document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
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
        this.getEventDetailsDialog().close();
    }

    renderEventDetails(detailsElement, repoCode, extensionId) {
        const eventDetailsUrl = `${this.getContext()}/easyhac/repository/${repoCode}/extension/${extensionId}/latest-event`;
        const dialog = this.getEventDetailsDialog();
        let headerText;
        let eventState;
        fetch(eventDetailsUrl, {
            method: 'GET',
            headers: this.getHeader(),
        })
            .then(async (response) => {
                if (response.ok) {
                    const data = await response.json();
                    render(this.#getDialogHtml(data), detailsElement);
                    headerText = `Logs for latest event ('${data.eventId}') on Easy extension '${data.extensionId}'`;
                    eventState = 'Information';
                } else if (response.status === 404) {
                    console.log(detailsElement);
                    render(html`
                        <div>No events found.</div>`, detailsElement);
                    headerText = 'Not Found';
                    eventState = 'Warning';
                } else {
                    const data = await response.text();
                    render(html`
                        <div>${data || response.status}</div>`, detailsElement);
                    headerText = 'Error';
                    eventState = 'Error';
                }
                return Promise.resolve();
            })
            .catch((error) => {
                render(html`
                    <div>Error occurred while retrieving the event logs</div>`, detailsElement);
                headerText = 'Error';
                eventState = 'Error';
                return Promise.reject(error);
            })
            .finally(() => {
                dialog.setAttribute('header-text', headerText);
                dialog.setAttribute('state', eventState);
            });
    }

    #getDialogHtml(eventLogJSONData) {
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
                    ${null == eventLogJSONData.extensionVersion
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
                            <ui5-badge color-scheme="${COLOR_SCHEME_BY_STATUS[eventLogJSONData.status]}">
                                <ui5-icon name="${BADGE_ICON_BY_STATUS[eventLogJSONData.status]}"
                                          slot="icon"></ui5-icon>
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
            <ui5-panel width="100%" accessible-role="Complementary" header-text="Cluster Event Details By Node Type"
                       class="full-width">
                ${this.formatEventDetailsFromLogs(clusterLogs)}
            </ui5-panel>
        `;
    }

    formatEventDetailsFromLogs(clusterLogs) {
        if (null == clusterLogs) {
            return html`
                <ui5-label wrapping-type="Normal">Preparing to process event....</ui5-label> `;
        } else {
            return html`
                <ui5-panel width="100%" accessible-role="Complementary" header-text="Cluster Event Details By Node Type"
                           className="full-width">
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
                <ui5-panel width="100%" accessible-role="Complementary"
                           header-text="Cluster Event Details By Node of type - ${nodeType}" class="full-width">
                    <ui5-tabcontainer tab-layout="Inline" fixed>
                        ${clusterLogsByNodeType.map((logsByNode) => this.getNodeTab(logsByNode))}
                    </ui5-tabcontainer>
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
                            <br/>`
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
                                <ui5-icon name="${BADGE_ICON_BY_STATUS[clusterLogsByNode.status]}"
                                          slot="icon"></ui5-icon>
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

    getHeader() {
        const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
        const csrf = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
        const h = new Headers();
        h.append(csrfHeader, csrf);
        return h;
    }

    getEventDetailsDialog() {
        return document.getElementById(`event-details-dialog`);
    }

    open(event) {
        const eventDetail = event.detail;

        const eventDetailsDialog = this.getEventDetailsDialog();
        if (eventDetailsDialog.isOpen()) {
            eventDetailsDialog.close();
        }
        let detailsSection = document.getElementById('event-details-section');
        while (detailsSection.lastElementChild) {
            detailsSection.removeChild(detailsSection.lastElementChild);
        }

        const detailsElement = document.createElement('div');
        detailsSection.appendChild(detailsElement);
        event.target.accessibilityAttributes = {
            hasPopup: 'dialog',
            controls: eventDetailsDialog.id,
        };

        this.renderEventDetails(detailsElement, eventDetail.repoCode, eventDetail.extensionId);
        eventDetailsDialog.show();
    }
}

customElements.define('easy-event-details', EasyEventDetails);
