/* eslint-disable no-undef */
const ESLintPlugin = require('eslint-webpack-plugin');

module.exports = {
  entry: './src/js/main.js',
  devtool: 'source-map',
  plugins: [new ESLintPlugin()],
  output: {
    path: `${__dirname}/static`,
    filename: 'bundle.js',
    clean: true,
  },
  module: {
    rules: [{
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
    }],
  },
};
