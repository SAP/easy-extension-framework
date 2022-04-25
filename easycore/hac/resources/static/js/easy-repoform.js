import { LitElement, html } from 'lit';

export class EasyRepoForm extends LitElement {
  static get properties() {
    return {
      configUpdateUrl: { type: String },
      redeployBeanUrl: { type: String },
      redeployExtUrl: { type: String },
      csrfParam: { type: String },
      csrf: { type: String },
      shouldStoreSecret: { type: Boolean },
    };
  }

  constructor() {
    super();
    this.configUpdateUrl = '';
    this.csrf = '';
    this.shouldStoreSecret = false;
  }

  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <div class="fd-row">
        <div
          class="fd-col fd-col--12 fd-col-md--6 fd-col-lg--6"
          id="configProps"
        >
          <form
            id="gitDetails"
            action="${this.configUpdateUrl}"
            redeploy-bean-url="${this.redeployBeanUrl}"
            redeploy-ext-url="${this.redeployExtUrl}"
            method="POST"
          >
            <input
              type="hidden"
              name="${this.csrfParam}"
              value="${this.csrf}"
            />
            <div class="fd-form-item">
              <label class="fd-form-label" for="repoURL">Repo URL</label>
              <input
                class="fd-input"
                type="text"
                id="repoURL"
                name="repoURL"
                placeholder="Git repository URL"
              />

              <label class="fd-form-label" for="repoBranch">Repo Branch</label>
              <input
                class="fd-input"
                type="text"
                id="repoBranch"
                name="repoBranch"
                placeholder="Git branch"
              />

              <fieldset class="fd-fieldset">
                <legend class="fd-fieldset__legend">Authentication</legend>
                <div class="fd-form-group">
                  <div class="fd-form-item">
                    <input
                      type="checkbox"
                      class="fd-checkbox"
                      id="add-authentication"
                      name="add-authentication"
                    />
                    <label class="fd-checkbox__label" for="add-authentication">
                      <div class="fd-checkbox__label-container">
                        <span class="fd-checkbox__text"
                          >Add user/password authentication</span
                        >
                      </div>
                    </label>
                  </div>

                  <div class="fd-form-item">
                    <label class="fd-form-label" for="userId"
                      >User name (optional)</label
                    >
                    <input
                      class="fd-input"
                      type="text"
                      id="userId"
                      name="userId"
                      placeholder="User name"
                      disabled
                    />
                  </div>

                  <div class="fd-form-item">
                    <label class="fd-form-label" for="secret"
                      >Secret (optional)</label
                    >
                    <input
                      class="fd-input"
                      type="password"
                      id="secret"
                      name="secret"
                      placeholder="Secret / password"
                      disabled
                    />
                  </div>
                </div>
              </fieldset>
            </div>
          </form>
        </div>
      </div>
      <div class="fd-row">
        <div class="fd-col">
          <div class="prepend-top">
            Click <strong>Update Configuration</strong> to connect to the Repo
            and deploy latest extensions
          </div>
          <c:if test="${!this.shouldStoreSecret}">
            <div
              class="fd-message-strip fd-message-strip--warning fd-message-strip--dismissible"
              role="alert"
              id="fwYq4606"
            >
              <p class="fd-message-strip__text">
                System property is set to not store password in-memory
                configuration map, but use it every time from input field above.
                To change "easy.repository.secret.store" to
                <strong>true</strong>.
              </p>
              <button
                class="fd-button fd-button--transparent fd-button--compact fd-message-strip__close"
                aria-controls="fwYq4606"
                aria-label="Close"
              >
                <i class="sap-icon--decline"></i>
              </button>
            </div>
          </c:if>
        </div>
      </div>
      <div class="fd-row">
        <div class="prepend-top append-bottom fd-col">
          <button
            class="fd-button fd-button--negative fd-button--toggled"
            id="validate-button"
            data-url="${this.validateUrl}"
          >
            <span class="fn-button__text">Validate</span>
            <span class="sap-icon icon-refresh"></span>
          </button>
          <button
            class="fd-button fd-button--emphasized"
            id="updateConfig-button"
            data-url="${this.configUpdateUrl}"
          >
            Update Configuration
          </button>
          <button
            class="fd-button fd-button--emphasized"
            id="redeployBean-button"
            data-url="${this.redeployBeanUrl}"
          >
            Reload Beans
          </button>
          <button
            class="fd-button fd-button--emphasized"
            id="redeployExtn-button"
            data-url="${this.redeployExtUrl}"
          >
            Redeploy Extensions
          </button>
        </div>
      </div>
    `;
  }
}

customElements.define('easy-repoform', EasyRepoForm);
