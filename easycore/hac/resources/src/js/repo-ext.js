/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

import { LitElement, html } from 'lit';
import '@ui5/webcomponents/dist/Table';
import '@ui5/webcomponents/dist/TableColumn';
import '@ui5/webcomponents/dist/TableRow';
import '@ui5/webcomponents/dist/TableCell';
import '@ui5/webcomponents/dist/Avatar';
import '@ui5/webcomponents/dist/Icon';
import '@ui5/webcomponents-icons/dist/add';
import '@ui5/webcomponents-icons/dist/redo';
import '@ui5/webcomponents-icons/dist/refresh';
import '@ui5/webcomponents-icons/dist/undo';
import '@ui5/webcomponents/dist/Button';
import '@ui5/webcomponents/dist/BusyIndicator';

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
          return Promise.resolve();
        }
        this.busy = false;
        const error = data || res.status;
        window.hac.global.error(`Error in Git settings ${error}`, 10000);
        return Promise.reject(error);
      })
      .catch((error) => {
        console.error(error);
        this.busy = false;
        window.hac.global.error('Error in communication with server', 10000);
        return Promise.reject(error);
      });
  }

  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <ui5-table class="ext-table" no-data-text="No Data">
        <ui5-table-column slot="columns" style="width: 5rem">
          <span style="line-height: 1.4rem">Icon</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" style="width: 12rem">
          <span style="line-height: 1.4rem">Name</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" min-width="600" popin-text="Description" demand-popin>
          <span style="line-height: 1.4rem">Description</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" min-width="600" popin-text="Version">
          <span style="line-height: 1.4rem">Version</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" popin-text="Actions" demand-popin>
          <span style="line-height: 1.4rem">Actions</span>
        </ui5-table-column>

        ${this.extensions.map(
          (ext) => html`<ui5-table-row>
            <ui5-table-cell>
              <ui5-avatar shape="Square">
                <img src="${ext.icon}" alt="extension icon" />
              </ui5-avatar>
            </ui5-table-cell>
            <ui5-table-cell>${ext.name}</ui5-table-cell>
            <ui5-table-cell>${ext.description}</ui5-table-cell>
            <ui5-table-cell>${ext.availableVersion}</ui5-table-cell>
            <ui5-table-cell>
              <ui5-busy-indicator id="busy-container" .active=${this.busy} size="Large">
                <ui5-button
                  icon="${ext.installed ? 'redo' : 'add'}"
                  class="easy-buttons-margin"
                  tooltip="${ext.installed ? 'Upgrade to version ' + ext.availableVersion : 'Install version ' + ext.availableVersion}"
                  @click=${this.buttonClick}
                  accessible-name-ref="lblInstall"
                  .disabled=${ext.installedVersion === ext.availableVersion}
                  design="${ext.installed ? 'Emphasized' : 'Positive'}"
                  data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/install"
                ></ui5-button>
                <ui5-button
                  icon="refresh"
                  class="easy-buttons-margin"
                  tooltip="Redeploy ${ext.installed ? ext.installedVersion : ''}"
                  .disabled=${!ext.installed}
                  @click=${this.buttonClick}
                  accessible-name-ref="lblRedeploy"
                  design="Emphasized"
                  data-url="/easyhac/repository/${this.repoCode}/extension/${ext.id}/redeploy"
                ></ui5-button>
                <ui5-button
                  icon="undo"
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
          </ui5-table-row>`
        )}
      </ui5-table>
    `;
  }
}

customElements.define('repo-ext', RepoExt);
