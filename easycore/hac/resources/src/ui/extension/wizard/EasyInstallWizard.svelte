<svelte:options customElement="easy-installwizard" />

<script lang="ts">
  /// <reference path="../../../../types/json-editor.d.ts" />
  /*
   * Copyright (c) 2023. SAP SE or an SAP affiliate company. All rights reserved.
   */
  import { onMount, onDestroy } from 'svelte';
  import '@ui5/webcomponents/dist/Tag';
  import '@ui5/webcomponents/dist/Button';
  import '@ui5/webcomponents/dist/TextArea';
  import '@ui5/webcomponents/dist/Title';
  import '@ui5/webcomponents/dist/Bar.js';
  import '@ui5/webcomponents/dist/Dialog.js';
  import '@ui5/webcomponents-fiori/dist/Wizard.js';
  import '@ui5/webcomponents-icons/dist/hint';
  import '@ui5/webcomponents-icons/dist/save';
  import { JSONEditor } from '@json-editor/json-editor';

  let extension: any = null;
  let eventType: string | undefined = undefined;
  let installMethod: any = undefined;
  let editor: any = null;
  let currentStep = 0;
  let totalSteps = 2;

  onMount(() => {
    document.addEventListener('easy-installwizard-open', handleOpen);
  });

  onDestroy(() => {
    document.removeEventListener('easy-installwizard-open', handleOpen);
    if (editor) {
      editor.destroy();
    }
  });

  function handleOpen(event: Event) {
    const customEvent = event as CustomEvent;
    const eventDetail = customEvent.detail;

    extension = fetchExtension(eventDetail);
    eventType = eventDetail.eventType;
    installMethod = eventDetail.action?.bind(eventDetail.bind);

    // Clean up existing editor if it exists
    if (editor) {
      editor.destroy();
    }

    // Create the editor with the schema definition
    const configurationSchema = { schema: extension.configurationSchema };

    JSONEditor.defaults.options.disable_edit_json = true;
    JSONEditor.defaults.options.disable_collapse = true;
    JSONEditor.defaults.options.disable_title = true;
    JSONEditor.defaults.options.disable_properties = true;
    JSONEditor.defaults.options.theme = 'bootstrap5';
    JSONEditor.defaults.options.table_border = true;

    setTimeout(() => {
      const editorHolder = document.getElementById('editor_holder');
      if (editorHolder) {
        editor = new JSONEditor(editorHolder, configurationSchema);

        const currentValue = extension.configuration;

        editor.on('ready', () => {
          const defaultValue = editor.getValue();
          const mergedValue = {
            ...defaultValue,
            ...currentValue,
          };
          editor.setValue(mergedValue);
        });
      }
    }, 100);

    if (extension != null) {
      currentStep = 0;
      const installDialog = document.getElementById('easy-install-dialog') as any;
      if (installDialog) {
        installDialog.show();
      }
    } else {
      console.error('Easy Install Wizard: Extension Details are not found!');
    }
  }

  function close() {
    const installDialog = document.getElementById('easy-install-dialog') as any;
    if (installDialog) {
      installDialog.close();
    }
  }

  function next() {
    if (currentStep < totalSteps - 1) {
      currentStep++;
    }
  }

  function back() {
    if (currentStep > 0) {
      currentStep--;
    }
  }

  function install() {
    const configuration = editor.getValue();

    // Dispatch custom event for refresh
    document.dispatchEvent(
      new CustomEvent('easy-refresh-extension', {
        detail: {
          config: false,
          configuration: JSON.stringify(configuration, null, '\t'),
        },
        bubbles: true,
        composed: true,
      })
    );

    // Trigger the install action
    if (installMethod) {
      const mockEvent = {
        target: {
          getAttribute: (attr: string) => {
            if (attr === 'data-extensionId') return extension?.id;
            if (attr === 'data-eventType') return eventType;
            if (attr === 'data-configuration') return JSON.stringify(configuration, null, '\t');
            return null;
          },
        },
      };
      installMethod(mockEvent);
    }

    close();
  }

  function fetchExtension(eventDetail: any) {
    const extensionId = eventDetail.extensionId;

    for (const ext of eventDetail.extensions || []) {
      if (ext.id === extensionId) {
        return ext;
      }
    }

    return null;
  }
</script>

<ui5-dialog header-heading="Wizard" id="easy-install-dialog" class="easy-dialog-medium">
  <ui5-wizard content-layout="SingleStep" id="easy-install-wizard">
    <ui5-wizard-step icon="hint" title-text="Description" selected={currentStep === 0} disabled={currentStep !== 0}>
      <div class="container">
        {#if extension?.thumbnail}
          <div>
            <img width="240" height="180" alt="Extension thumbnail" src={extension.thumbnail} />
          </div>
        {/if}

        {#if extension?.tags}
          <div>
            {#each extension.tags as tag}
              <ui5-tag color-scheme="10">{tag}</ui5-tag>
            {/each}
          </div>
        {/if}

        <div class="easy-wizard-section">
          <ui5-title>{extension?.name || ''}</ui5-title>
        </div>

        {#if extension?.version}
          <div class="easy-wizard-field">
            <b>Version:</b>
            {extension.version?.available}@{extension.revision?.available}
          </div>
        {/if}

        {#if extension?.authors}
          <div class="easy-wizard-field">
            <b>Author(s):</b>
            {extension.authors?.join(', ')}
          </div>
        {/if}

        {#if extension?.description}
          <div class="easy-wizard-actions">
            <div>
              <b>Description:</b>
              <div>
                <div>{extension.description}</div>
              </div>
            </div>
          </div>
        {/if}
      </div>
    </ui5-wizard-step>

    <ui5-wizard-step icon="save" title-text="Configuration" selected={currentStep === 1} disabled={currentStep !== 1}>
      <div class="container">
        <div class="row">
          <div id="editor_holder"></div>
        </div>
      </div>
    </ui5-wizard-step>
  </ui5-wizard>

  <ui5-bar id="footer" slot="footer" design="Footer">
    {#if currentStep > 0}
      <ui5-button
        role="button"
        tabindex="0"
        id="easy-install-previousbutton"
        design="Emphasized"
        slot="endContent"
        on:click={back}
        on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && back()}
      >
        Back
      </ui5-button>
    {/if}

    {#if currentStep < totalSteps - 1}
      <ui5-button
        role="button"
        tabindex="0"
        id="easy-install-nextbutton"
        design="Emphasized"
        slot="endContent"
        on:click={next}
        on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && next()}
      >
        Next
      </ui5-button>
    {/if}

    {#if currentStep === totalSteps - 1}
      <ui5-button
        role="button"
        tabindex="0"
        id="easy-install-installbutton"
        design="Emphasized"
        slot="endContent"
        on:click={install}
        on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && install()}
      >
        Install
      </ui5-button>
    {/if}

    <ui5-button
      role="button"
      tabindex="0"
      id="easy-install-cancelbutton"
      design="Transparent"
      slot="endContent"
      on:click={close}
      on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && close()}
    >
      Cancel
    </ui5-button>
  </ui5-bar>
</ui5-dialog>
