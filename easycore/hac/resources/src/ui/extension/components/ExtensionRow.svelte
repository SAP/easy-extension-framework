<script lang="ts">
  /*
   * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
   */
  import { createEventDispatcher } from 'svelte';
  import type { Extension } from '../../../stores/extension-store';
  import { InstallerEventType } from '../../../services/installer/installer-event-type';
  import { DESIGN_BY_STATUS, PROGRESS_STYLE_BY_STATUS } from '../../common/ui-enums';

  // Import UI5 Web Components
  import '@ui5/webcomponents/dist/TableRow.js';
  import '@ui5/webcomponents/dist/TableCell.js';
  import '@ui5/webcomponents/dist/Avatar';
  import '@ui5/webcomponents/dist/Label';
  import '@ui5/webcomponents/dist/Tag';
  import '@ui5/webcomponents/dist/Button';
  import '@ui5/webcomponents/dist/BusyIndicator';
  import '@ui5/webcomponents/dist/ProgressIndicator';
  import '@ui5/webcomponents-icons/dist/add';
  import '@ui5/webcomponents-icons/dist/synchronize';
  import '@ui5/webcomponents-icons/dist/delete';
  import '@ui5/webcomponents-icons/dist/search';

  // Props
  export let extension: Extension;
  export let repoCode = '';
  export let busy = false;

  const dispatch = createEventDispatcher();

  function performAction(extensionId: string, eventType: string, configuration?: any) {
    dispatch('action', {
      extensionId,
      eventType,
      configuration,
    });
  }

  function handleInstallClick() {
    if (extension.configurationSchema) {
      // Open install wizard dialog
      document.dispatchEvent(
        new CustomEvent('easy-installwizard-open', {
          detail: {
            extensionId: extension.id,
            extensions: [extension],
            repoCode: repoCode,
            eventType: InstallerEventType.INSTALL_EXTENSION,
          },
        })
      );
    } else {
      performAction(extension.id, InstallerEventType.INSTALL_EXTENSION);
    }
  }

  function handleReinstallClick() {
    performAction(extension.id, InstallerEventType.RELOAD_EXTENSION);
  }

  function handleUninstallClick() {
    performAction(extension.id, InstallerEventType.UNINSTALL_EXTENSION);
  }

  function handleEventDetailsClick() {
    console.debug('[ExtensionRow] Dispatching open-easy-event-details event', {
      extensionId: extension.id,
      repoCode: repoCode,
    });
    document.dispatchEvent(
      new CustomEvent('open-easy-event-details', {
        detail: {
          extensionId: extension.id,
          repoCode: repoCode,
        },
      })
    );
  }
</script>

<ui5-table-row>
  <ui5-table-cell>
    <ui5-avatar shape="Square">
      <img src={extension.thumbnail} alt="extension icon" />
    </ui5-avatar>
  </ui5-table-cell>

  <ui5-table-cell>
    <ui5-label>{extension.name}</ui5-label>
    {#if extension.orphaned}
      <ui5-tag design="Critical">Orphaned</ui5-tag>
    {/if}
  </ui5-table-cell>

  <ui5-table-cell>
    <ui5-label>{extension.description}</ui5-label>
  </ui5-table-cell>

  <ui5-table-cell>
    <ui5-label>
      {#if extension.localRepo}
        Local
      {:else if extension.installed}
        {extension.version?.installed}@{extension.revision?.installed}
      {:else}
        -
      {/if}
    </ui5-label>
  </ui5-table-cell>

  <ui5-table-cell>
    <ui5-busy-indicator id="busy-container" active={busy} size="Large">
      <!-- Install/Update Button -->
      <ui5-button
        role="button"
        tabindex="0"
        icon={extension.installed === true && extension.localRepo ? 'synchronize' : 'add'}
        class="easy-buttons-margin easy-button-spacing"
        tooltip={extension.installed === true && extension.localRepo
          ? 'Update latest'
          : `Install version ${extension.version?.available}@${extension.revision?.available}`}
        on:click={handleInstallClick}
        on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && handleInstallClick()}
        accessible-name-ref="lblInstall"
        disabled={extension.orphaned === true || (!extension.localRepo && extension.revision?.installed === extension.revision?.available)}
        design={extension.installed === true ? 'Emphasized' : 'Positive'}
      >
      </ui5-button>

      <!-- Reinstall Button (only for non-local repos) -->
      {#if !extension.localRepo}
        <ui5-button
          role="button"
          tabindex="0"
          icon="synchronize"
          class="easy-buttons-margin easy-button-spacing"
          tooltip="Update"
          disabled={!extension.installed}
          on:click={handleReinstallClick}
          on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && handleReinstallClick()}
          accessible-name-ref="lblRedeploy"
          design="Emphasized"
        >
        </ui5-button>
      {/if}

      <!-- Uninstall Button -->
      <ui5-button
        role="button"
        tabindex="0"
        icon="delete"
        class="easy-buttons-margin easy-button-spacing"
        tooltip="Uninstall"
        design="Negative"
        disabled={!extension.installed}
        on:click={handleUninstallClick}
        on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && handleUninstallClick()}
        accessible-name-ref="lblUninstall"
      >
      </ui5-button>
    </ui5-busy-indicator>
  </ui5-table-cell>

  <ui5-table-cell>
    {#if extension.lastEventStatus}
      <ui5-progress-indicator
        id="extension-progress-indicator-{repoCode}-{extension.id}"
        value={Number(extension.progressPercentage) || 0}
        class="easy-progress-indicator"
        value-state={PROGRESS_STYLE_BY_STATUS[extension.lastEventStatus]}
      >
      </ui5-progress-indicator>
    {/if}
  </ui5-table-cell>

  <ui5-table-cell>
    {#if extension.lastEventStatus}
      <ui5-button
        role="button"
        tabindex="0"
        id="extension-status-button-{repoCode}-{extension.id}"
        icon="search"
        class="easy-buttons-margin easy-status-button"
        tooltip="{extension.lastEventStatus}. Click for details."
        design={DESIGN_BY_STATUS[extension.lastEventStatus]}
        icon-only=""
        on:click={handleEventDetailsClick}
        on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && handleEventDetailsClick()}
        accessible-name-ref="lblEventLogs"
      >
      </ui5-button>
    {/if}
  </ui5-table-cell>
</ui5-table-row>
