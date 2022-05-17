import { LitElement, html } from 'lit';
import '@ui5/webcomponents/dist/TabContainer';
import '@ui5/webcomponents/dist/Tab';
import '@ui5/webcomponents/dist/Label';

export default class RepoTabs extends LitElement {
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

  // eslint-disable-next-line class-methods-use-this
  render() {
    return html`
      <ui5-tabcontainer class="full-width" id="repo-tabc">
        <ui5-tab text="Repository #1">
          <ui5-label>
            <div>URL</div>
            <easy-extensions></easy-extensions>
          </ui5-label>
        </ui5-tab>
        <ui5-tab text="Repository #2">
          <ui5-label>
            Quibusdam, veniam! Architecto debitis iusto ad et, asperiores quisquam perferendis reprehenderit ipsa voluptate minus minima, perspiciatis cum.
            Totam harum necessitatibus numquam voluptatum.
          </ui5-label>
        </ui5-tab>
      </ui5-tabcontainer>
    `;
  }
}

customElements.define('repo-tabs', RepoTabs);
