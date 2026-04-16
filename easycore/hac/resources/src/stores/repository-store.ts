/**
 * Svelte store for managing repository state across components
 */
import { writable } from 'svelte/store';

export interface Repository {
  code: string;
  name: string;
  description?: string;
  url?: string;
  lastUpdated?: string;
  status?: string;
  [key: string]: any;
}

/**
 * Create a custom repository store with helper methods
 */
function createRepositoryStore() {
  const { subscribe, set, update } = writable<Repository[]>([]);

  return {
    subscribe,
    /**
     * Set the entire list of repositories
     */
    setRepositories: (repositories: Repository[]) => set(repositories),
    /**
     * Update a specific repository by code
     */
    updateRepository: (code: string, updates: Partial<Repository>) => {
      update((repos) => repos.map((repo) => (repo.code === code ? { ...repo, ...updates } : repo)));
    },
    /**
     * Reset the store to empty
     */
    reset: () => set([]),
  };
}

export const repositoryStore = createRepositoryStore();
