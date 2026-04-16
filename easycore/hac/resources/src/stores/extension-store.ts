/**
 * Svelte store for managing extension state across components
 */
import { writable } from 'svelte/store';

export interface Extension {
  code: string;
  id: string;
  name: string;
  description?: string;
  version?: {
    available?: string;
    installed?: string;
  };
  revision?: {
    available?: string;
    installed?: string;
  };
  installedVersion?: string;
  lastEventStatus?: string;
  lastEventId?: string;
  progressPercentage?: string;
  thumbnail?: string;
  installed?: boolean;
  orphaned?: boolean;
  localRepo?: boolean;
  repoCode?: string;
  configurationSchema?: any;
  tags?: string[];
  authors?: string[];
  [key: string]: any;
}

/**
 * Create a custom extension store with helper methods
 */
function createExtensionStore() {
  const { subscribe, set, update } = writable<Extension[]>([]);

  return {
    subscribe,
    /**
     * Set extensions for a specific repository (merges with existing extensions from other repos)
     */
    setExtensions: (extensions: Extension[], repoCode?: string) => {
      update((existingExts) => {
        // Use explicit repoCode or try to infer from first extension
        const repo = repoCode || extensions[0]?.repoCode;

        console.debug(`[ExtensionStore] setExtensions called with ${extensions.length} extensions for repo: ${repo}`);
        console.debug(`[ExtensionStore] Current store has ${existingExts.length} extensions`);

        if (!repo) {
          // If no repoCode at all, just set the extensions (fallback behavior)
          console.debug('[ExtensionStore] No repoCode found, replacing entire store');
          return extensions;
        }

        // Remove existing extensions from this repo
        const otherRepoExts = existingExts.filter((ext) => ext.repoCode !== repo);
        console.debug(`[ExtensionStore] Keeping ${otherRepoExts.length} extensions from other repos`);

        // Add the new extensions for this repo (ensuring they have the correct repoCode)
        const extensionsWithRepo = extensions.map((ext) => ({ ...ext, repoCode: repo }));
        const newStore = [...otherRepoExts, ...extensionsWithRepo];
        console.debug(`[ExtensionStore] New store will have ${newStore.length} total extensions`);

        return newStore;
      });
    },
    /**
     * Update a specific extension by code
     */
    updateExtension: (code: string, updates: Partial<Extension>) => {
      update((exts) => exts.map((ext) => (ext.code === code ? { ...ext, ...updates } : ext)));
    },
    /**
     * Reset the store to empty
     */
    reset: () => set([]),
  };
}

export const extensionStore = createExtensionStore();
