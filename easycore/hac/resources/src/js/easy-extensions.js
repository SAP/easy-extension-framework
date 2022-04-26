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
          <div id="listExt">
            <div id="configTableWrapper" style="margin-top: 10px;">
              <table id="Extn-List" style="width: 100%" config-data-url="${this.resultsUrl}">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Version</th>
                    <th>Groovy</th>
                  </tr>
                </thead>
              </table>
            </div>
          </div>
          <div id="Refresh">
            <div></div>
            <div></div>
          </div>
        </div>
      </div>
    `;
  }
}

customElements.define('easy-extensions', EasyExtensions);
