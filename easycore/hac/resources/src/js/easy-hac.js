/* eslint-disable class-methods-use-this */
import { LitElement, html } from 'lit';

export default class EasyHac extends LitElement {
  createRenderRoot() {
    return this;
  }

  render() {
    return html`
      <div class="prepend-top fd-container" id="content">
        <slot></slot>
      </div>
    `;
  }
}

customElements.define('easy-hac', EasyHac);
