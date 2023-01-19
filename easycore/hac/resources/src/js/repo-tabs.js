/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

import { LitElement, html } from 'lit';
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

export default class RepoTabs extends LitElement {
  static get properties() {
    return {
      repoUrl: { type: String },
      repoList: { type: Array },
      busy: { type: Boolean },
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
    this.repoUrl = '';
    this.repoList = [];
    this.busy = false;
  }

  createRenderRoot() {
    return this;
  }

  async getRepositories() {
    const ctx = document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    fetch(ctx + this.repoUrl, {
      method: 'GET',
      headers: this.getHeader(),
    })
      .then(async (res) => {
        if (res.ok) {
          const data = await res.json();
          this.repoList = data || [];
          console.log(data);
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

  connectedCallback() {
    super.connectedCallback();
    this.getRepositories();
  }

  buttonClick(event) {
    const ctx = document.querySelector('#contextPathHolder')?.getAttribute('data-contextPath');
    this.busy = true;
    this.validated = false;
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
          return Promise.resolve();
        }
        this.validated = false;
        this.busy = false;
        const error = data || res.status;
        window.hac.global.error(`Error in Git settings ${error}`, 10000);
        return Promise.reject(error);
      })
      .then(() => {
        this.getRepositories();
        return Promise.resolve();
      })
      .catch((error) => {
        console.error(error);
        this.busy = false;
        window.hac.global.error('Error in communication with server', 10000);
        return Promise.reject(error);
      });
  }

  // eslint-disable-next-line class-methods-use-this
  render() {
    if (this.repoList.length === 0) {
      return html`
        <ui5-panel fixed="true" accessible-role="Complementary" class="full-width">
          <h3 class="content-color">No repository configured.</h3>
          <ui5-label wrapping-type="Normal">Please configure an easy repository that contains easy extensions.</ui5-label>
        </ui5-panel>
      `;
    } else {
      return html`
        <ui5-tabcontainer fixed="true" class="full-width" id="repo-tabc">
          ${this.repoList.map(
            (repo) => html` <ui5-tab text="${repo.name}">
              <repo-ext .repoCode=${repo.code} .extensions=${repo.extensions}></repo-ext>
              <div class="prepend-top">
                <ui5-busy-indicator id="busy-container" .active=${this.busy} size="Large">
                  <ui5-button
                    icon="download"
                    class="easy-buttons-margin"
                    design="Emphasized"
                    @click=${this.buttonClick}
                    .disabled=${!repo.validated}
                    id="updateConfig-button"
                    data-url="/easyhac/repository/${repo.code}/update"
                    tooltip="Retrieve latest extension versions from remote repository"
                    icon-end
                  >
                    Update
                  </ui5-button>
                </ui5-busy-indicator>
              </div>
            </ui5-tab>`
          )}
        </ui5-tabcontainer>
      `;
    }
  }
}

customElements.define('repo-tabs', RepoTabs);
