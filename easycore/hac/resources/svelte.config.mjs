import sveltePreprocess from 'svelte-preprocess';

export default {
  preprocess: sveltePreprocess({
    typescript: true
  }),
  compilerOptions: {
    customElement: true
  }
};
