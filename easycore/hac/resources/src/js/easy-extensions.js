import { LitElement, html } from 'lit';

export default class EasyExtensions extends LitElement {
  static get properties() {
    return {
      resultsUrl: { type: String },
    };
  }

  constructor() {
    super();
    this.resultsUrl = '';
  }

  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <div class="fd-row">
        <div class="fd-col">
          <div id="configTableWrapper" style="margin-top: 10px;">
            <table id="Extn-List" style="width: 100%" config-data-url="${this.resultsUrl}">
              <thead>
                <tr>
                  <th>Icon</th>
                  <th>Name</th>
                  <th>Description</th>                  
                  <th>Version</th>
                </tr>
              </thead>
            </table>
          </div>
        </div>
      </div>
    `;
  }
}

customElements.define('easy-extensions', EasyExtensions);
