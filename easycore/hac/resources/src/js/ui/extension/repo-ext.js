/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

import {html, LitElement} from 'lit';
import '@ui5/webcomponents/dist/Input.js';
import '@ui5/webcomponents/dist/Table';
import '@ui5/webcomponents/dist/TableColumn';
import '@ui5/webcomponents/dist/TableRow';
import '@ui5/webcomponents/dist/TableCell';
import '@ui5/webcomponents/dist/Avatar';
import '@ui5/webcomponents/dist/Icon';
import '@ui5/webcomponents/dist/Label';
import '@ui5/webcomponents/dist/Badge';
import '@ui5/webcomponents-icons/dist/AllIcons';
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
import EasyExtensionService from '../../services/extension/easy-extension-service';
import {InstallerEventType} from '../../services/installer/installer-event-type';
import {DESIGN_BY_STATUS, PROGRESS_STYLE_BY_STATUS} from '../common/ui-enums';
import EasyInstallerService from '../../services/installer/easy-installer-service';

class RepoExt extends LitElement {
    static get properties() {
        return {
            easyExtensionService: {type: EasyExtensionService},
            easyInstallerService: {type: EasyInstallerService},
            extensions: {type: Array},
            repoCode: {type: String},
            busy: {type: Boolean},
            filterValue: {type: String},
        };
    }

    constructor() {
        super();
        this.easyExtensionService = new EasyExtensionService();
        this.easyInstallerService = new EasyInstallerService();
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

        document.addEventListener('easy-refresh-extension', (e) => this.refreshExtension(e));
    }

    refreshExtension(e) {
        console.log('Refresh Extension bubbles: ' + e.bubbles);
        console.log('Refresh Extension configuration: ' + e.config);
        //this.getExtensions();
    }

    hasExtensionsWithRunningEvents() {
        let extensionsWithRunningEvents = this.extensions.filter((extension) => {
            return extension.lastEventStatus === 'RUNNING';
        });
        return extensionsWithRunningEvents !== undefined && extensionsWithRunningEvents.length > 0;
    }

    getContextPath() {
        return document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    }

    getExtensions() {
        console.debug(`Retrieving all extensions from repository '${this.repoCode}' ...`);
        this.easyExtensionService.getExtensionsForRepository(this.repoCode, this.getContextPath(), this.getHeader()).then((exts) => {
            this.extensions = exts;
            console.debug(`Retrieved extensions from repository '${this.repoCode}'.`);
            console.debug(this.extensions);
        }).catch((error) => {
            console.error(`Error occurred while retrieving extensions for repository '${this.repoCode}'.`, error);
            hac.global.error(error.response.message);
        }).finally(() => {
            if (this.busy && !this.hasExtensionsWithRunningEvents()) {
                hac.global.notify('Event processed. Please refer to logs for more details.');
                this.busy = false;
            }
        });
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

            <ui5-table-column slot="columns" style="max-width: 500px;" min-width="350" popin-text="Descri§ption"
                              demand-popin="">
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
                <img src="${ext.thumbnail}" alt="extension icon"/>
            </ui5-avatar>
        `;
    }

    renderName(ext) {
        return html`
            <ui5-label>${ext.name}</ui5-label>
            ${ext.orphaned ? html`
                <ui5-badge color-scheme="1">Orphaned</ui5-badge>` : ''}
        `;
    }

    renderDescription(ext) {
        return html`
            <ui5-label>${ext.description}</ui5-label> `;
    }

    renderVersion(ext) {
        return html`
            <ui5-label>
                ${ext.localRepo ? 'Local' : ext.installed ? ext.version.installed + '@' + ext.revision.installed : '-'}
            </ui5-label> `;
    }

    renderInstallButton(ext) {
        return html`
            <ui5-button
                    icon="${ext.installed === true && ext.localRepo ? 'synchronize' : 'add'}"
                    style="margin-right: 10px;"
                    class="easy-buttons-margin"
                    tooltip="${ext.installed === true && ext.localRepo ? 'Update latest' : `Install version ${ext.version.available}@${ext.revision.available}`}"
                    @click=${ext.installed === true ? this.performAction : this.openInstallDialog}
                    accessible-name-ref="lblInstall"
                    .disabled=${ext.orphaned === true || (!ext.localRepo && ext.revision.installed === ext.revision.available)}
                    design="${ext.installed === true ? 'Emphasized' : 'Positive'}"
                    data-extensionId=${ext.id}
                    data-eventType=${InstallerEventType.INSTALL_EXTENSION}
                    data-configuration-schema="${ext.configurationSchema}"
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
                    tooltip="Update"
                    .disabled=${!ext.installed}
                    @click=${this.performAction}
                    accessible-name-ref="lblRedeploy"
                    design="Emphasized"
                    data-extensionId=${ext.id}
                    data-eventType=${InstallerEventType.RELOAD_EXTENSION}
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
                    data-extensionId=${ext.id}
                    data-eventType=${InstallerEventType.UNINSTALL_EXTENSION}
            >
            </ui5-button>
        `;
    }

    renderActions(ext) {
        return html`
            <ui5-busy-indicator id="busy-container" .active=${this.busy} size="Large">
                ${this.renderInstallButton(ext)} ${ext.localRepo ? '' : this.renderReInstallButton(ext)}
                ${this.renderUnInstallButton(ext)}
            </ui5-busy-indicator>
        `;
    }

    renderEventStatus(ext) {
        if (ext.lastEventStatus) {
            return html`
                <ui5-progress-indicator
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

    renderEventDetailsButton(ext) {
        if (ext.lastEventStatus) {
            return html`
                <ui5-button
                        id="extension-status-button-${this.repoCode}-${ext.id}"
                        icon="search"
                        style="height: 20px;"
                        class="easy-buttons-margin"
                        tooltip="${ext.lastEventStatus}. Click for details."
                        design="${DESIGN_BY_STATUS[ext.lastEventStatus]}"
                        icon-only=""
                        @click=${this.publishShowEventDetailsEvent}
                        accessible-name-ref="lblEventLogs"
                        data-extensionId="${ext.id}"
                        data-repo-code="${ext.repoCode}"
                >
                </ui5-button>`;
        } else {
            return html``;
        }
    }

    publishShowEventDetailsEvent(event) {
        const button = event.target;
        const extensionId = button.getAttribute('data-extensionId');
        const repoCode = button.getAttribute('data-repo-code');
        document.dispatchEvent(
            new CustomEvent('open-easy-event-details', {
                detail: {
                    extensionId: extensionId,
                    repoCode: repoCode,
                    bind: this,
                },
            }),
        );
    }

    render() {
        return html`
            <ui5-input placeholder="Search an extension..." @change=${this.filterValueChanged}></ui5-input>
            <ui5-table class="ext-table" no-data-text="No Data" growing="Scroll" sticky-column-header>
                ${this.renderTableHeader()}
                ${this.extensions.filter(this.filterExtensions, this).map(
                        (ext) => html`
                            <ui5-table-row ui5-table-row>
                                <ui5-table-cell>${this.renderThumbnail(ext)}</ui5-table-cell>
                                <ui5-table-cell>${this.renderName(ext)}</ui5-table-cell>
                                <ui5-table-cell>${this.renderDescription(ext)}</ui5-table-cell>
                                <ui5-table-cell>${this.renderVersion(ext)}</ui5-table-cell>
                                <ui5-table-cell>${this.renderActions(ext)}</ui5-table-cell>
                                <ui5-table-cell>${this.renderEventStatus(ext)}</ui5-table-cell>
                                <ui5-table-cell>${this.renderEventDetailsButton(ext)}</ui5-table-cell>
                            </ui5-table-row>`,
                )}
            </ui5-table>
        `;
    }

    performAction(event) {
        this.busy = true;
        const button = event.target;
        const extensionId = button.getAttribute('data-extensionId');
        const eventType = button.getAttribute('data-eventType');
        const configuration = button.getAttribute('data-configuration');

        this.processInstallerEvent(eventType, extensionId, configuration).then((response) => {
            if (response.eventId) {
                hac.global.notify(`${response.message}. EventId: ${response.eventId}`);
            } else {
                hac.global.notify(response.message);
            }
            console.debug(`Perform action triggered for event type: ${eventType}`);
        }).catch((error) => {
            console.log(error);
            hac.global.error(error.response.message);
        }).finally(() => {
            this.getExtensions();
            this.busy = false;
        });
    }

    processInstallerEvent(eventType, extensionId, configuration) {
        switch (eventType) {
            case InstallerEventType.INSTALL_EXTENSION :
                return this.easyInstallerService.installExtension(this.repoCode, extensionId, configuration, this.getContextPath(), this.getHeader());
            case InstallerEventType.RELOAD_EXTENSION:
                return this.easyInstallerService.reinstallExtension(this.repoCode, extensionId, this.getContextPath(), this.getHeader());
            case InstallerEventType.UNINSTALL_EXTENSION:
                return this.easyInstallerService.uninstallExtension(this.repoCode, extensionId, this.getContextPath(), this.getHeader());
            default:
                return Promise.reject({
                    message: 'Unknown event type',
                });
        }
    }

    openInstallDialog(event) {
        const button = event.target;
        const configurationSchema = button.getAttribute('data-configuration-schema');
        if (configurationSchema) {
            const eventType = button.getAttribute('data-eventType');
            const extensionId = button.getAttribute('data-extensionId');
            document.dispatchEvent(
                new CustomEvent('easy-installwizard-open', {
                    detail: {
                        extensionId: extensionId,
                        extensions: this.extensions,
                        repoCode: this.repoCode,
                        eventType: eventType,
                        action: this.performAction,
                        bind: this,
                    },
                }),
            );
        } else {
            this.performAction(event);
        }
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
