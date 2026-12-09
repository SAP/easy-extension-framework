/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 *
 * BrowserSync configuration for development server.
 *
 * Note: API mocking is now handled by MSW (Mock Service Worker).
 * See src/mocks/ for mock setup and index-mock.html for mock development mode.
 */

module.exports = {
  files: ['index.html', 'index-mock.html', 'static/js/*.js', 'static/*.js', 'static/css'],
  server: {
    baseDir: './',
    index: 'index.html',
  },
  port: 3000,
  logLevel: 'info',
  logPrefix: 'Browsersync',
  logConnections: false,
  logFileChanges: true,
  logSnippet: true,
  open: false,
  notify: false,
  watchEvents: ['change'],
};
