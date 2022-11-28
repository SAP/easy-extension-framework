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
import '@ui5/webcomponents-icons/dist/save';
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
    return html`
      <ui5-tabcontainer fixed="true" class="full-width" id="repo-tabc">
        ${this.repoList.map(
          (repo) => html`<ui5-tab text="${repo.name}">
            <ui5-breadcrumbs>
              <ui5-breadcrumbs-item .href=${repo.url} target="_blank">${repo.url}</ui5-breadcrumbs-item>
              <ui5-breadcrumbs-item>${repo.branch}</ui5-breadcrumbs-item>
              <ui5-breadcrumbs-item>(${repo.code})</ui5-breadcrumbs-item>
            </ui5-breadcrumbs>

            <div>
              <span>Status:&nbsp;</span>

              ${repo.validated
                ? html`<ui5-badge color-scheme="7"> <ui5-icon name="accept" slot="icon"></ui5-icon>Validated </ui5-badge>`
                : html`<ui5-badge color-scheme="2"> <ui5-icon name="decline" slot="icon"></ui5-icon>Not-Validated </ui5-badge>`}
              <div><ui5-icon accessibleName="extension location" name="open-folder"></ui5-icon> ${repo.location}</div>
            </div>

            <repo-ext .repoCode=${repo.code} .extensions=${repo.extensions}></repo-ext>

            <div class="prepend-top">
              <ui5-busy-indicator id="busy-container" .active=${this.busy} size="Large">
                <ui5-button
                  icon="save"
                  class="easy-buttons-margin"
                  design="Emphasized"
                  @click=${this.buttonClick}
                  .disabled=${!repo.validated}
                  id="updateConfig-button"
                  data-url="/easyhac/repository/${repo.code}/update"
                >
                  Pull from repository
                </ui5-button>
                <ui5-button
                  icon="redo"
                  class="easy-buttons-margin"
                  @click=${this.buttonClick}
                  .disabled=${!repo.validated}
                  id="redeployExtn-button"
                  data-url="/easyhac/repository/${repo.code}/redeploy"
                >
                  Redeploy Extensions
                </ui5-button>
              </ui5-busy-indicator>
            </div>
          </ui5-tab>`
        )}
      </ui5-tabcontainer>
    `;
  }
}

customElements.define('repo-tabs', RepoTabs);
