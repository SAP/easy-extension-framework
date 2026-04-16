<script lang="ts">
  /*
   * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
   */
  import { createEventDispatcher } from 'svelte';
  import type { Extension } from '../../../stores/extension-store';
  import ExtensionRow from './ExtensionRow.svelte';

  // Import UI5 Web Components
  import '@ui5/webcomponents/dist/Table';
  import '@ui5/webcomponents/dist/TableHeaderRow.js';
  import '@ui5/webcomponents/dist/TableHeaderCell.js';
  import '@ui5/webcomponents/dist/TableGrowing.js';

  // Props
  export let extensions: Extension[] = [];
  export let repoCode = '';
  export let busy = false;

  const dispatch = createEventDispatcher();

  // Debug: Log when extensions change
  $: {
    console.debug('[ExtensionTable] Extensions changed:', extensions.length, 'items for repo:', repoCode);
    if (extensions.length > 0) {
      console.debug('[ExtensionTable] First extension:', extensions[0]);
    }
  }

  function handleAction(event: CustomEvent) {
    // Bubble the action event up to the parent component
    dispatch('action', event.detail);
  }
</script>

<ui5-table class="ext-table" no-data-text="No Data" overflow-mode="Popin" growing="Scroll" sticky>
  <ui5-table-header-row slot="headerRow">
    <ui5-table-header-cell width="100px" importance={-3} popin-hidden>
      <span>Thumbnail</span>
    </ui5-table-header-cell>

    <ui5-table-header-cell width="150px">
      <span>Name</span>
    </ui5-table-header-cell>

    <ui5-table-header-cell min-width="300px" importance={-4} popin-hidden>
      <span>Description</span>
    </ui5-table-header-cell>

    <ui5-table-header-cell width="120px" importance={-2} popin-hidden>
      <span>Installed Version</span>
    </ui5-table-header-cell>

    <ui5-table-header-cell width="120px" importance={-1} popin-hidden>
      <span>Actions</span>
    </ui5-table-header-cell>

    <ui5-table-header-cell width="60px">
      <span>Status</span>
    </ui5-table-header-cell>
    <ui5-table-header-cell width="60px" importance={-5} popin-hidden>
      <span></span>
    </ui5-table-header-cell>
  </ui5-table-header-row>

  {#each extensions as ext (ext.code || ext.id)}
    <ExtensionRow extension={ext} {repoCode} {busy} on:action={handleAction} />
  {/each}
</ui5-table>
