/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

/* eslint-disable no-undef */

module.exports = {
  entry: './src/js/main.js',
  devtool: 'source-map',
  mode: 'development',
  output: {
    path: `${__dirname}/static`,
    filename: 'bundle.js',
    clean: {
      keep: /(css|js|img)\//,
    },
  },
  module: {
    rules: [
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
};
