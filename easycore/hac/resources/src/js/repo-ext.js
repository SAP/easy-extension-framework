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
import '@ui5/webcomponents/dist/Label';
import '@ui5/webcomponents/dist/Badge';
import '@ui5/webcomponents-icons/dist/add';
import '@ui5/webcomponents-icons/dist/synchronize';
import '@ui5/webcomponents-icons/dist/delete';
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

  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <ui5-table class="ext-table" no-data-text="No Data" growing="Scroll">
        <ui5-table-column slot="columns" style="width: 5rem">
          <span style="line-height: 1.4rem">Thumbnail</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" style="width: 12rem">
          <span style="line-height: 1.4rem">Name</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" min-width="600" popin-text="Description" demand-popin>
          <span style="line-height: 1.4rem">Description</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" min-width="600" popin-text="Version">
          <span style="line-height: 1.4rem">Installed Version</span>
        </ui5-table-column>

        <ui5-table-column slot="columns" popin-text="Actions" demand-popin>
          <span style="line-height: 1.4rem">Actions</span>
        </ui5-table-column>

        ${this.extensions.map(
          (ext) => html`<ui5-table-row>
            <ui5-table-cell>
              <ui5-avatar shape="Square">
                <img src="${ext.thumbnail}" alt="extension icon" />
              </ui5-avatar>
            </ui5-table-cell>
            <ui5-table-cell>
              <ui5-label>${ext.name}</ui5-label>
              ${ext.orphaned ? html`<ui5-badge color-scheme="1">Orphaned</ui5-badge>` : ''}
            </ui5-table-cell>
            <ui5-table-cell>${ext.description}</ui5-table-cell>
            <ui5-table-cell>${ext.installed ? ext.version.installed + '@' + ext.revision.installed : '-'}</ui5-table-cell>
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
          </ui5-table-row>`
        )}
      </ui5-table>
    `;
  }
}

customElements.define('repo-ext', RepoExt);
