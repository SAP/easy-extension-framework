import { LitElement, html } from 'lit';
import '@ui5/webcomponents/dist/Icon';
import '@ui5/webcomponents-icons/dist/AllIcons';
import '@ui5/webcomponents/dist/Button';
import '@ui5/webcomponents/dist/MessageStrip';
import '@ui5/webcomponents/dist/Input';
import '@ui5/webcomponents/dist/Label';
import '@ui5/webcomponents/dist/features/InputElementsFormSupport';
import '@ui5/webcomponents/dist/Panel';
import '@ui5/webcomponents/dist/BusyIndicator';

export default class EasyRepoForm extends LitElement {
  static get properties() {
    return {
      configUpdateUrl: { type: String },
      redeployBeanUrl: { type: String },
      redeployExtUrl: { type: String },
      validateUrl: { type: String },
      csrfParam: { type: String },
      csrf: { type: String },
      inRepoUrl: { type: String },
      inRepoBranch: { type: String },
      inRepoUsername: { type: String },
      inRepoPwd: { type: String },
      credentials: { type: Boolean },
      validated: { type: Boolean },
      busy: { type: Object },
    };
  }

  constructor() {
    super();
    this.configUpdateUrl = '';
    this.csrf = '';
    this.credentials = false;
    this.validated = false;
    this.busy = undefined;
  }

  firstUpdated() {
    const uidInput = document.querySelector('#userId');
    const pwdInput = document.querySelector('#secret');
    uidInput.addEventListener('change', this.clearValidation);
    pwdInput.addEventListener('change', this.clearValidation);
    this.renderRoot.querySelectorAll('ui5-message-strip').forEach((messageStrip) => {
      messageStrip.addEventListener('close', () => {
        messageStrip.parentNode.removeChild(messageStrip);
      });
    });
    this.busy = this.renderRoot.querySelector('ui5-busy-indicator');
  }

  clearValidation() {
    this.validated = false;
  }

  toggleCheck() {
    this.credentials = !this.credentials;
  }

  // eslint-disable-next-line class-methods-use-this
  dtRefresh() {
    if (window.dt !== undefined) {
      window.dt.api().ajax.reload();
    }
  }

  // eslint-disable-next-line class-methods-use-this
  buttonClick(event) {
    this.busy.active = true;
    this.validated = false;
    const button = event.target;
    const f = document.querySelector('#gitDetails');
    const actionUrl = button.getAttribute('data-url');
    fetch(actionUrl, {
      method: f.method,
      body: new FormData(f),
    })
      .then(async (res) => {
        const data = await res.text();
        if (window.dt !== undefined) {
          window.dt.api().clear();
        }

        if (res.ok) {
          switch (data) {
            case 'DONE':
              window.hac.global.notify('Git settings are valid.');
              this.validated = true;
              break;
            case 'configparam.redeploy.ext.event.success':
              window.hac.global.notify('Redeploying Extensions successfull.');
              this.dtRefresh();
              this.validated = true;
              break;
            case 'configparam.redeploy.ext.error':
              window.hac.global.error('Error in redeploying extensions', 10000);
              this.dtRefresh();
              this.validated = false;
              break;
            case 'AUTHENTICATION_REQUIRED':
              window.hac.global.error(`Error in validation: ${data}`, 10000);
              this.validated = false;
              break;
            case 'configparam.gitrepo.nochange':
              window.hac.global.notify('Saved. No change in repository configuration.');
              this.validated = true;
              break;
            case 'configparam.gitrepo.update.success':
              window.hac.global.notify('Updated config params and Easy Extensions deployed.');
              this.validated = true;
              this.dtRefresh();
              break;
            default:
              window.hac.global.error(`Could not connect to the Repo. Error in configuration! Detail: ${data}`, 10000);
          }
          this.dtRefresh();
          this.busy.active = false;
          return Promise.resolve();
        }
        this.validated = false;
        this.busy.active = false;
        const error = data || res.status;
        window.hac.global.error(`Error in Git settings ${error}`, 10000);
        return Promise.reject(error);
      })
      .catch((error) => {
        console.error(error);
        this.busy.active = false;
        window.hac.global.error('Error in communication with server', 10000);
        return Promise.reject(error);
      });
  }

  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <div class="fd-row">
        <div class="fd-col fd-col--12 fd-col-md--8 fd-col-lg--6" id="configProps">
          <form
            id="gitDetails"
            action="${this.configUpdateUrl}"
            redeploy-bean-url="${this.redeployBeanUrl}"
            redeploy-ext-url="${this.redeployExtUrl}"
            data-url="${this.validateUrl}"
            method="post"
          >
            <input type="hidden" name="${this.csrfParam}" value="${this.csrf}" />
            <div class="fd-form-item">
              <ui5-label for="repoURL" required show-colon>Repo URL</ui5-label>
              <ui5-input
                required
                id="repoURL"
                name="repoURL"
                .value=${this.inRepoUrl}
                placeholder="Git repository URL"
                style="width: 100%"
                type="URL"
                @change=${this.clearValidation}
                @input=${this.clearValidation}
              ></ui5-input>

              <ui5-label required show-colon for="repoBranch">Repo Branch</ui5-label>
              <ui5-input
                required
                id="repoBranch"
                name="repoBranch"
                .value=${this.inRepoBranch}
                placeholder="Git branch"
                style="width: 100%"
                @change=${this.clearValidation}
                @input=${this.clearValidation}
              ></ui5-input>

              <ui5-panel accessible-role="Complementary" header-text="Git User Credentials (optional)" class="full-width">
                <ui5-label for="userId" show-colon>User name</ui5-label>
                <ui5-input
                  id="userId"
                  name="userId"
                  @change=${this.clearValidation}
                  .value=${this.inRepoUsername}
                  placeholder="User name"
                  style="width: 100%"
                  @input=${this.clearValidation}
                ></ui5-input>

                <ui5-label for="secret" show-colon>Secret / GitHub token</ui5-label>
                <ui5-input
                  type="Password"
                  id="secret"
                  @change=${this.clearValidation}
                  name="secret"
                  .value=${this.inRepoPwd}
                  placeholder="Secret / password"
                  style="width: 100%"
                  @input=${this.clearValidation}
                ></ui5-input>
              </ui5-panel>
            </div>
          </form>
        </div>
      </div>
      <div class="fd-row">
        <div class="fd-col">
          <div class="prepend-top"></div>
          <ui5-message-strip design="Information" hide-close-button>
            Click <strong>Update Configuration</strong> to connect to the Repo and deploy latest extensions.
          </ui5-message-strip>
        </div>
      </div>
      <div class="fd-row">
        <ui5-busy-indicator id="busy-container" size="Large">
          <div class="prepend-top append-bottom fd-col">
            <ui5-button
              icon="save"
              design="Emphasized"
              @click=${this.buttonClick}
              .disabled=${this.validated}
              id="updateConfig-button"
              data-url="${this.configUpdateUrl}"
            >
              Update Configuration
            </ui5-button>
            <ui5-button icon="refresh" @click=${this.buttonClick} .disabled=${!this.validated} id="redeployExtn-button" data-url="${this.redeployExtUrl}">
              Redeploy Extensions
            </ui5-button>
          </div>
        </ui5-busy-indicator>
      </div>
    `;
  }
}

customElements.define('easy-repoform', EasyRepoForm);
