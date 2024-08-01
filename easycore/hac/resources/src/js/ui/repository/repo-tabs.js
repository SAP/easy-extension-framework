/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

import {html, LitElement} from 'lit';
import '@ui5/webcomponents/dist/TabContainer';
import '@ui5/webcomponents/dist/Tab';
import '@ui5/webcomponents/dist/Breadcrumbs';
import '@ui5/webcomponents/dist/BreadcrumbsItem';
import '@ui5/webcomponents/dist/Button';
import '@ui5/webcomponents/dist/BusyIndicator';
import '@ui5/webcomponents/dist/Badge';
import '@ui5/webcomponents/dist/Icon';
import '@ui5/webcomponents-icons/dist/download';
import '@ui5/webcomponents-icons/dist/redo';
import '@ui5/webcomponents-icons/dist/accept';
import '@ui5/webcomponents-icons/dist/decline';
import '@ui5/webcomponents-icons/dist/open-folder';
import RepositoryService from '../../services/repository/repository-service';
import EasyInstallerService from '../../services/installer/easy-installer-service';

class RepoTabs extends LitElement {
    static get properties() {
        return {
            repositoryService: {type: RepositoryService},
            easyInstallerService: {type: EasyInstallerService},
            repoList: {type: Array},
            busy: {type: Boolean},
        };
    }

    // eslint-disable-next-line class-methods-use-this
    getHeader() {
        const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
        const csrf = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
        const h = new Headers();
        h.append(csrfHeader, csrf);
        return h;
    }

    constructor() {
        super();
        this.repositoryService = new RepositoryService();
        this.easyInstallerService = new EasyInstallerService();
        this.repoList = [];
        this.busy = false;
    }

    createRenderRoot() {
        return this;
    }

    getContextPath() {
        return document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    }

    getRepositories() {
        console.debug('Retrieving all configured repositories...');
        this.repositoryService.getRepositories(this.getContextPath(), this.getHeader()).then((repositories) => {
            this.repoList = repositories;
            console.debug(this.repoList);
            console.debug('Retrieved configured repositories.');
        }).catch((error) => {
            console.error('Error occurred while retrieving configured repositories.', error);
            hac.global.error(error.response.message);
        });
    }

    connectedCallback() {
        super.connectedCallback();
        this.getRepositories();
    }

    buttonClick(event) {
        const repositoryCode = event.target.getAttribute('repo-code');
        console.debug(`Updating repository '${repositoryCode}' from the remote...`);
        this.busy = true;
        this.validated = false;
        this.easyInstallerService.updateRepository(repositoryCode, this.getContextPath(), this.getHeader()).then((response) => {
            this.validated = true;
            if (response.eventId) {
                hac.global.notify(`${response.message}. EventId: ${response.eventId}`);
            } else {
                hac.global.notify(response.message);
            }
            console.debug(`Updated repository '${repositoryCode}' from the remote.`);
            this.getRepositories();
        }).catch((error) => {
            this.validated = false;
            hac.global.error(error.response.message);
            console.error(`Error occurred while updating repository '${repositoryCode}' from remote.`, error);
        }).finally(() => {
            this.busy = false;
        });
    }

    // eslint-disable-next-line class-methods-use-this
    render() {
        if (this.repoList.length === 0) {
            return html`
                <ui5-panel fixed="true" accessible-role="Complementary" class="full-width">
                    <h3 class="content-color">No repository configured.</h3>
                    <ui5-label wrapping-type="Normal">Please configure an Easy repository that contains valid Easy
                        extensions.
                    </ui5-label>
                </ui5-panel>
            `;
        }
        return html`
            <ui5-tabcontainer fixed="true" class="full-width" id="repo-tabs-container">
                ${this.repoList.map(
                        (repo) => html`
                            <ui5-tab text="${repo.name}">
                                <div>
                                    <repo-ext .repoCode=${repo.code} .extensions=${repo.extensions}></repo-ext>
                                </div>
                                <div class="prepend-top">
                                    <ui5-busy-indicator id="busy-container" .active=${this.busy} size="Large">
                                        <ui5-button
                                                icon="download"
                                                class="easy-buttons-margin"
                                                design="Emphasized"
                                                @click=${this.buttonClick}
                                                .disabled=${!repo.validated}
                                                id="updateConfig-button"
                                                repo-code=${repo.code}
                                                tooltip="Retrieve latest extension versions from remote repository"
                                                icon-end
                                        >
                                            Update
                                        </ui5-button>
                                    </ui5-busy-indicator>
                                </div>
                            </ui5-tab>`,
                )}
            </ui5-tabcontainer>
            <easy-installwizard></easy-installwizard>
            <easy-event-details></easy-event-details>
        `;
    }
}

customElements.define('repo-tabs', RepoTabs);
