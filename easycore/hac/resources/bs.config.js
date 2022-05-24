const REPOS = [
  {
    code: 'aa',
    name: 'fsd',
    url: 'https://gitlab.com/pwolanski.sap/easy_extensions_demo.git',
    branch: 'main',
    login: 'pwolanski.sap',
    validated: true,
    location: '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa',
    extensions: [
      {
        name: 'easyrest',
        version: '0.0.1',
        path: '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/easyrest',
        init: '',
        groovyMainPath: null,
        groovyTestPath: null,
        groovySrcExtensionPath:
          '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/easyrest',
      },
      {
        name: 'flexiblesearch',
        version: '0.0.1',
        path: '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/flexiblesearch',
        init: '',
        groovyMainPath: null,
        groovyTestPath: null,
        groovySrcExtensionPath:
          '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/flexiblesearch',
      },
      {
        name: 'demo',
        version: '0.0.1',
        path: '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/demo',
        init: null,
        groovyMainPath: 'lib/src/main/groovy',
        groovyTestPath: 'lib/src/test/groovy',
        groovySrcExtensionPath:
          '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/demo/lib/src/main/groovy',
      },
      {
        name: 'helloworld',
        version: '0.0.1',
        path: '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/helloworld',
        init: 'Init.groovy',
        groovyMainPath: 'src/main/groovy',
        groovyTestPath: 'src/test/groovy',
        groovySrcExtensionPath:
          '/Users/i303764/SAPDevelop/src/cx-boosters/env/commerce-cloud-emea-sandbox/core-customize/hybris/temp/hybris/easy_extensions/aa/helloworld/src/main/groovy',
      },
    ],
  },
  {
    code: 'abc',
    name: 'ddf',
    url: 'https://github.tools.sap/I303764/easy-beans.git',
    branch: 'main',
    login: null,
    validated: true,
    location: null,
    extensions: [],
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
      route: '/hac/easyhac/repositories',
      handle: function (req, res, next) {
        res.write(JSON.stringify(REPOS));
        res.end();
        next();
      },
    },
  ],
};
