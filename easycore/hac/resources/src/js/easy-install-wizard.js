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
  constructor() {
    super();
  }

  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <ui5-dialog stretch header-heading="Wizard" id="easy-install-dialog">
        <ui5-wizard content-layout="SingleStep" id="easy-install-wizard">
          <ui5-wizard-step icon="hint" title-text="Description" selected>  
            <div class="container">
              <div class="row">
                <img id="easy-install-extensionimage" width="400" height="400" alt="Easy Extension Image" />
              </div>
              <div class="row">
                <ui5-badge color-scheme="10">Tag 1</ui5-badge>
                <ui5-badge color-scheme="10">Tag 2</ui5-badge>
                <ui5-badge color-scheme="10">Tag 3</ui5-badge>
              </div>
              <div class="row">
                <ui5-title id="easy-install-extensiontitle"></ui5-title>
              </div>
              <div class="row" id="easy-install-extensionversion"></div>               
              <div class="row"><b>Author</b></div>
              <div class="row">Author Name</div>
              <div class="row"><b>Description</b></div>
              <div class="row" id="easy-install-extensiondescription"></div>              
            </div>
          </ui5-wizard-step>
          <ui5-wizard-step icon="save" title-text="Configuration" disabled>
            <ui5-textarea id="easy-install-extensionconfiguration" placeholder="Enter Configuration" growing></ui5-textarea>
          </ui5-wizard-step>
        </ui5-wizard>
        <ui5-bar id="footer" slot="footer" design="Footer">
          <ui5-button id="easy-install-previousbutton" design="Emphasized" slot="endContent" @click=${this.back.bind(this)}>Back</ui5-button>
          <ui5-button id="easy-install-nextbutton" design="Emphasized" slot="endContent" @click=${this.next.bind(this)}>Next</ui5-button>
          <ui5-button id="easy-install-installbutton" design="Emphasized" slot="endContent" @click=${this.install.bind(this)}>Install</ui5-button>
          <ui5-button id="id="easy-install-cancelbutton" design="Transparent" slot="endContent" @click=${this.close}>Cancel</ui5-button>
          <button id="easy-install-installbuttoninternal" style="display:none;">Internal Install</button>
        </ui5-bar>
      </ui5-dialog>
    `;
  }

  open(event) {
    const eventDetail = event.detail;
    const extensionId = this.#fetchExtensionId(eventDetail.actionUrl);
    const extensionDetails = this.#fetchExtensionDetails(extensionId, eventDetail.extensions);

    if (extensionDetails != null) {
      const imageTag = document.getElementById('easy-install-extensionimage');
      imageTag.src = extensionDetails.thumbnail;

      const extensionTitle = document.getElementById('easy-install-extensiontitle');
      extensionTitle.innerText = extensionDetails.name;

      const extensionVersion = document.getElementById('easy-install-extensionversion');
      extensionVersion.innerText = 'Version: ' + extensionDetails.version.available + '@' + extensionDetails.revision.available;

      const extensionDescription = document.getElementById('easy-install-extensiondescription');
      extensionDescription.innerText = extensionDetails.description;

      const extensionConfiguration = document.getElementById('easy-install-extensionconfiguration');
      extensionConfiguration.value = JSON.stringify(
        {
          extensionDetails: extensionDetails,
          configuration: {
            sampleParameter: 'Sample Value',
            sampleParameterArray: ['one', 'two', 'three'],
          },
        },
        null,
        ' '
      );

      const internalInstallButton = document.getElementById('easy-install-installbuttoninternal');
      internalInstallButton.dataset.url = eventDetail.actionUrl;
      internalInstallButton.onclick = eventDetail.action.bind(eventDetail.bind);

      const wizard = document.getElementById('easy-install-wizard');
      const index = wizard.getSelectedStepIndex();
      this.#setButtonVisibility(index, wizard.children.length);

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

  next() {
    const wizard = document.getElementById('easy-install-wizard');
    const index = wizard.getSelectedStepIndex();

    const nextStep = Array.from(wizard.children)[index + 1];
    nextStep.selected = true;
    nextStep.disabled = false;

    const currentStep = Array.from(wizard.children)[index];
    currentStep.selected = false;
    currentStep.disabled = true;

    this.#setButtonVisibility(index + 1, wizard.children.length);
  }

  back() {
    const wizard = document.getElementById('easy-install-wizard');
    const index = wizard.getSelectedStepIndex();

    const previousStep = Array.from(wizard.children)[index - 1];
    previousStep.selected = true;
    previousStep.disabled = false;

    const currentStep = Array.from(wizard.children)[index];
    currentStep.selected = false;
    currentStep.disabled = true;

    this.#setButtonVisibility(index - 1, wizard.children.length);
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

  #fetchExtensionId(extensionInstallUrl) {
    const match = extensionInstallUrl.match(/\/extension\/([^\/]+)/);
    return match ? match[1] : null;
  }

  #fetchExtensionDetails(extensionId, extensions) {
    for (const extension of extensions) {
      if (extension.id === extensionId) {
        return extension;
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
