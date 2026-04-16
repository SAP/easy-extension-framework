<svelte:options customElement="repo-tabs" />

<script lang="ts">
  /*
   * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
   */
  import { onMount } from 'svelte';
  import RepositoryService from '../../services/repository/repository-service';
  import EasyInstallerService from '../../services/installer/easy-installer-service';
  import { getCSRFHeaders, getContextPath } from '../../utils/http-utils';
  import { handleApiError } from '../../utils/error-utils';
  import { notifyResponse } from '../../utils/notification-utils';

  // Import UI5 Web Components
  import '@ui5/webcomponents/dist/TabContainer';
  import '@ui5/webcomponents/dist/Tab';
  import '@ui5/webcomponents/dist/Breadcrumbs';
  import '@ui5/webcomponents/dist/BreadcrumbsItem';
  import '@ui5/webcomponents/dist/Button';
  import '@ui5/webcomponents/dist/BusyIndicator';
  import '@ui5/webcomponents/dist/Tag';
  import '@ui5/webcomponents/dist/Icon';
  import '@ui5/webcomponents/dist/Panel';
  import '@ui5/webcomponents/dist/Label';
  import '@ui5/webcomponents-icons/dist/download';
  import '@ui5/webcomponents-icons/dist/redo';
  import '@ui5/webcomponents-icons/dist/accept';
  import '@ui5/webcomponents-icons/dist/decline';
  import '@ui5/webcomponents-icons/dist/open-folder';

  // Services
  const repositoryService = new RepositoryService();
  const easyInstallerService = new EasyInstallerService();

  // State
  let repoList: any[] = [];
  let busy = false;

  onMount(() => {
    getRepositories();
  });

  async function getRepositories() {
    console.debug('Retrieving all configured repositories...');
    try {
      repoList = await repositoryService.getRepositories(getContextPath(), getCSRFHeaders());
      console.debug(repoList);
      console.debug('Retrieved configured repositories.');
    } catch (error: any) {
      handleApiError(error, 'RepoTabs', 'Failed to retrieve repositories');
    }
  }

  async function buttonClick(event: Event) {
    const target = event.target as HTMLElement;
    const repositoryCode = target.getAttribute('repo-code');
    if (!repositoryCode) return;

    console.debug(`Updating repository '${repositoryCode}' from the remote...`);
    busy = true;
    try {
      const response: any = await easyInstallerService.updateRepository(repositoryCode, getContextPath(), getCSRFHeaders());
      notifyResponse(response);
      console.debug(`Updated repository '${repositoryCode}' from the remote.`);
      await getRepositories();
    } catch (error: any) {
      handleApiError(error, 'RepoTabs', 'Failed to update repository');
    } finally {
      busy = false;
    }
  }
</script>

{#if repoList.length === 0}
  <ui5-panel fixed={true} accessible-role="Complementary" class="full-width">
    <h3 class="content-color">No repository configured.</h3>
    <ui5-label wrapping-type="Normal"> Please configure an Easy repository that contains valid Easy extensions. </ui5-label>
  </ui5-panel>
{:else}
  <ui5-tabcontainer id="repo-tabs-container">
    {#each repoList as repo}
      <ui5-tab text={repo.name}>
        <div>
          <repo-ext repoCode={repo.code}></repo-ext>
        </div>
        <div class="prepend-top">
          <ui5-busy-indicator id="busy-container" active={busy} size="Large">
            <ui5-button
              role="button"
              tabindex="0"
              icon="download"
              class="easy-buttons-margin"
              design="Emphasized"
              on:click={buttonClick}
              on:keydown={(e: KeyboardEvent) => e.key === 'Enter' && buttonClick(e)}
              disabled={!repo.validated}
              id="updateConfig-button"
              repo-code={repo.code}
              tooltip="Retrieve latest extension versions from remote repository"
              icon-end
            >
              Update
            </ui5-button>
          </ui5-busy-indicator>
        </div>
      </ui5-tab>
    {/each}
  </ui5-tabcontainer>
  <easy-installwizard></easy-installwizard>
  <easy-event-details></easy-event-details>
{/if}
