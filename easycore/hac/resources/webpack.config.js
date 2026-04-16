/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

/* eslint-disable no-undef */

module.exports = {
  entry: {
    main: './src/main.js',
    'mock-init': './src/mock-init.js', // Separate entry for mock initialization
  },
  devtool: 'source-map',
  mode: 'development',
  output: {
    path: `${__dirname}/static`,
    filename: (pathData) => {
      // Output main entry as bundle.js for backward compatibility
      return pathData.chunk.name === 'main' ? 'bundle.js' : '[name].js';
    },
    publicPath: '/static/', // CRITICAL: Set explicit publicPath for chunk loading
    clean: {
      keep: /(css|js|img)\//,
    },
  },
  module: {
    rules: [
      {
        test: /\.svelte$/,
        use: {
          loader: 'svelte-loader',
          options: {
            compilerOptions: {
              customElement: true,  // CRITICAL: Enables Web Component compilation
            },
            preprocess: require('svelte-preprocess')({
              typescript: true
            }),
            emitCss: false,  // Inline styles in components
            hotReload: true,
          }
        }
      },
      {
        test: /\.ts$/,
        use: 'ts-loader',
        exclude: /node_modules/
      },
      {
        test: /\.m?js$/,
        exclude: /node_modules/,
        use: {
          loader: 'babel-loader',
          options: {
            presets: [
              [
                '@babel/preset-env',
                {
                  useBuiltIns: 'usage', // alternative mode: "entry"
                  corejs: 3, // default would be 2
                  targets: '> 0.25%, not dead',
                  // set your own target environment here (see Browserslist)
                },
              ],
            ],
          },
        },
      },
    ],
  },
  resolve: {
    extensions: ['.ts', '.js', '.svelte', '.json'],
    mainFields: ['svelte', 'browser', 'module', 'main'],
    conditionNames: ['svelte', 'browser', 'import']
  },
  performance: {
    hints: 'warning',
    maxAssetSize: 500000,  // 500 KB
    maxEntrypointSize: 1000000,  // 1 MB for main entry
  }
};
