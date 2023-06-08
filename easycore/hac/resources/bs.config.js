/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

const REPOS = [
  {
    code: 'a',
    name: 'abc',
    url: 'https://github1.com/a-beans.git',
    branch: 'main',
    login: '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',
    validated: true,
    location: '/opt/temp/easy_extensions/a',
    extensions: [
      {
        name: 'demo',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'sample',
        installed: true,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'easyrest',
        version: {
          available: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini'
        },
        repoCode: 'sample',
        installed: false,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'flexiblesearch',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'sample',
        installed: true,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'helloworld',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'sample',
        installed: true,
        orphaned: true,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
        lastEventStatus : "SUCCESS"
      },
    ],
  },
  {
    code: 'b',
    name: 'gitlab-one',
    url: 'https://gitlab.com/pwolanski.sap/easy_extensions_demo.git',
    branch: 'main',
    login: 'pwolanski.sap',
    validated: true,
    location: '/opt/temp/easy_extensions/b',
    extensions: [
      {
        name: 'demo',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'b',
        installed: true,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'easyrest',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'b',
        installed: true,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'flexiblesearch',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'b',
        installed: true,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
    ],
  },
  {
    code: 'c',
    name: 'gitlab-blank-one',
    url: 'https://gitlab.com/pwolanski.sap/my-blank-repo.git',
    branch: 'main',
    login: 'pwolanski.sap',
    validated: true,
    location: '/opt/temp/easy_extensions/c',
    extensions: [],
  },
  {
    code: 'df',
    name: 'yannicks-repo',
    url: 'https://github.com/YannickRobin/easy_extensions_demo.git',
    branch: 'main',
    login: null,
    validated: true,
    location: '/opt/temp/easy_extensions/df',
    extensions: [
      {
        name: 'Coin Exchange Rate',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'df',
        installed: true,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'Demo',
        version: {
          available: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini'
        },
        repoCode: 'df',
        installed: false,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'Easy REST',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'df',
        installed: true,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'Hello World',
        version: {
          available: '0.0.1',
          installed: '0.0.1'
        },
        revision: {
          available: 'n5jin4nini',
          installed: 'j89hne3h78'
        },
        repoCode: 'df',
        installed: true,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
      {
        name: 'Recently Viewed Products',
        version: {
          available: '0.0.1',
        },
        revision: {
          available: 'n5jin4nini',
        },
        repoCode: 'df',
        installed: false,
        orphaned: false,
        thumbnail: 'https://picsum.photos/200',
        description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
      },
    ],
  },
  {
    code: 'ss',
    name: 'dfsdf',
    url: 'https://github.com/YannickRobin/easy_extensions_demo.git',
    branch: 'main',
    login: null,
    validated: true,
    location: '/opt/temp/easy_extensions/ss',
    extensions: [
      {
        name: 'Coin Exchange Rate',
        version: {
          available: '0.0.1',
        },
        revision: {
          available: 'n5jin4nini',
        },
        repoCode: 'ss',
        installed: false,
        orphaned: false,
      },
      {
        name: 'Demo',
        version: {
          available: '0.0.1',
        },
        revision: {
          available: 'n5jin4nini',
        },
        repoCode: 'ss',
        installed: false,
        orphaned: false,
      },
      {
        name: 'Easy REST',
        version: {
          available: '0.0.1',
        },
        revision: {
          available: 'n5jin4nini',
        },
        repoCode: 'ss',
        installed: false,
        orphaned: false,
      },
      {
        name: 'Hello World',
        version: {
          available: '0.0.1',
        },
        revision: {
          available: 'n5jin4nini',
        },
        repoCode: 'ss',
        installed: false,
        orphaned: false,
      },
      {
        name: 'Recently Viewed Products',
        version: {
          available: '0.0.1',
        },
        revision: {
          available: 'n5jin4nini',
        },
        repoCode: 'ss',
        installed: false,
        orphaned: false,
      },
    ],
  },
];

module.exports = {
  files: ['index.html', 'static/js/*.js', 'static/*.js', 'static/css'],
  serve: {
    baseDir: 'static',
    index: 'index.html',
  },
  port: 3000,
  logLevel: 'debug',
  logPrefix: 'Browsersync',
  logConnections: false,
  logFileChanges: true,
  logSnippet: true,
  browser: ['google chrome'],
  watchEvents: ['change'],
  middleware: [
    {
      route: '/hac/easyhac/repositories/list',
      handle: function (req, res, next) {
        res.write(JSON.stringify(REPOS));
        res.end();
        next();
      },
    },
  ],
};
