/*
 * Copyright (c) 2023. SAP SE or an SAP affiliate company. All rights reserved.
 */

import { LitElement, html } from 'lit';
import '@ui5/webcomponents/dist/Badge';
import '@ui5/webcomponents/dist/Button';
import '@ui5/webcomponents/dist/TextArea';
import '@ui5/webcomponents/dist/Title';
import '@ui5/webcomponents-fiori/dist/Bar.js';
import '@ui5/webcomponents-fiori/dist/Wizard.js';
import '@ui5/webcomponents-icons/dist/hint';
import '@ui5/webcomponents-icons/dist/save';

export default class EasyInstallWizard extends LitElement {
  createRenderRoot() {
    return this;
  }

  static get properties() {
    return {
      extension: { type: Object },
      installUrl: { type: String },
      installMethod: { type: Object },
    };
  }

  constructor() {
    super();
    this.extensions = undefined;
    this.installUrl = undefined;
    this.installMethod = undefined;
  }

  render() {
    return html`
      <ui5-dialog header-heading="Wizard" id="easy-install-dialog">
        <ui5-wizard content-layout="SingleStep" id="easy-install-wizard">
          <ui5-wizard-step icon="hint" title-text="Description" selected>
            ${this.#renderThumbnail()}
            ${this.#renderTags()}
            <div style="padding-top: 10px;"><ui5-title>${this.extension?.name}</ui5-title></div>
            ${this.#renderVersion()}
            ${this.#renderAuthors()}
            ${this.#renderDescription()}
          </ui5-wizard-step>
          <ui5-wizard-step icon="save" title-text="Configuration" disabled>
            <ui5-textarea id="easy-install-extensionconfiguration" placeholder="Enter Configuration" growing
              value="${this.extension?.installConfiguration != null ? JSON.stringify(this.extension.installConfiguration, null, '\t') : ''}">
            </ui5-textarea>
          </ui5-wizard-step>
        </ui5-wizard>
        <ui5-bar id="footer" slot="footer" design="Footer">
          <ui5-button id="easy-install-previousbutton" design="Emphasized" slot="endContent" @click=${this.back.bind(this)}>Back</ui5-button>
          <ui5-button id="easy-install-nextbutton" design="Emphasized" slot="endContent" @click=${this.next.bind(this)}>Next</ui5-button>
          <ui5-button id="easy-install-installbutton" design="Emphasized" slot="endContent" @click=${this.install.bind(this)}>Install</ui5-button>
          <ui5-button id="id="easy-install-cancelbutton" design="Transparent" slot="endContent" @click=${this.close}>Cancel</ui5-button>
          <button id="easy-install-installbuttoninternal" style="display:none;" data-url="${this.installUrl}" @click="${
      this.installMethod
    }">Internal Install</button>
        </ui5-bar>
      </ui5-dialog>
    `;
  }

  #renderThumbnail() {
    if (undefined != this.extension && undefined != this.extension.thumbnail) {
      return html` <div>
        <img width="320" height="240" alt="Easy Extension Image" src=${this.extension.thumbnail} />
      </div>`;
    }
    return html``;
  }

  #renderTags() {
    if (undefined != this.extension && undefined != this.extension.tags) {
      return html` <div>${this.extension.tags.map((tag) => html`<ui5-badge color-scheme="10">${tag}</ui5-badge>`)}</div>`;
    }
    return html``;
  }

  #renderVersion() {
    if (undefined != this.extension && undefined != this.extension.version) {
      return html` <div style="padding-top: 5px;"><b>Version:</b> ${this.extension.version?.available}@${this.extension.revision?.available}</div>`;
    }
    return html``;
  }

  #renderAuthors() {
    if (undefined != this.extension && undefined != this.extension.authors) {
      return html` <div style="padding-top: 5px;"><b>Author(s):</b> ${this.extension.authors?.join(', ')}</div>`;
    }
    return html``;
  }

  #renderDescription() {
    if (undefined != this.extension && undefined != this.extension.description) {
      return html` <div style="padding-top: 15px;">
        <div>
          <b>Description:</b>
          <div>
            <div>${this.extension.description}</div>
          </div>
        </div>
      </div>`;
    }
    return html``;
  }

  open(event) {
    const eventDetail = event.detail;
    this.extension = this.#fetchExtension(eventDetail);
    this.installUrl = eventDetail.actionUrl;
    this.installMethod = eventDetail.action.bind(eventDetail.bind);

    if (this.extension != null) {
      const wizard = document.getElementById('easy-install-wizard');
      this.#displayStep(wizard, 0);

      const installDialog = document.getElementById('easy-install-dialog');
      installDialog.show();
    } else {
      console.error('Easy Install Wizard: Extension Details are not found!');
    }
  }

  close() {
    const installDialog = document.getElementById('easy-install-dialog');
    installDialog.close();
  }

  #displayStep(wizard, index) {
    const steps = Array.from(wizard.children);
    for (let i = 0; i < steps.length; i++) {
      if (i == index) {
        steps[i].selected = true;
        steps[i].disabled = false;
      } else {
        steps[i].selected = false;
        steps[i].disabled = true;
      }
    }

    this.#setButtonVisibility(index, wizard.children.length);
  }

  next() {
    const wizard = document.getElementById('easy-install-wizard');
    const index = wizard.getSelectedStepIndex();
    this.#displayStep(wizard, index + 1);
  }

  back() {
    const wizard = document.getElementById('easy-install-wizard');
    const index = wizard.getSelectedStepIndex();
    this.#displayStep(wizard, index - 1);
  }

  install() {
    const internalInstallButton = document.getElementById('easy-install-installbuttoninternal');
    const extensionConfiguration = document.getElementById('easy-install-extensionconfiguration');
    internalInstallButton.dataset.configuration = extensionConfiguration.value;

    internalInstallButton.click();

    this.close();
  }

  connectedCallback() {
    super.connectedCallback();
    document.addEventListener('easy-installwizard-open', this.open.bind(this));
  }
  disconnectedCallback() {
    document.removeEventListener('easy-installwizard-open', this.open.bind(this));
    super.disconnectedCallback();
  }

  #fetchExtension(eventDetail) {
    const match = eventDetail.actionUrl.match(/\/extension\/([^/]+)/);
    if (match) {
      const extensionId = match[1];

      for (const extension of eventDetail.extensions) {
        if (extension.id === extensionId) {
          return extension;
        }
      }
    }

    return null;
  }

  #setButtonVisibility = (index, totalItems) => {
    const nextButton = document.getElementById('easy-install-nextbutton');
    const prevButton = document.getElementById('easy-install-previousbutton');
    const installButton = document.getElementById('easy-install-installbutton');
    if (index === 0) {
      installButton.style.display = 'none';
      prevButton.style.display = 'none';
      nextButton.style.display = 'block';
    } else if (index === totalItems - 1) {
      prevButton.style.display = 'block';
      installButton.style.display = 'block';
      nextButton.style.display = 'none';
    } else {
      prevButton.style.display = 'block';
      nextButton.style.display = 'block';
    }
  };
}

customElements.define('easy-installwizard', EasyInstallWizard);
