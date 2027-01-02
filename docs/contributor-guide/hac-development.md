# SAP Commerce Administration Console Development

Solution is based on [yhacext][2] extension template, that extends SAP Commerce Administration Console (more details you can find: [Adding Functionality to Administration Console][3])

## Technology Stack

The Easy HAC frontend is built with [Angular][6] and compiled to Angular Elements (web components), so the output integrates with the SAP Commerce HAC cockpit without requiring a full Angular runtime on the host page. Styling uses SCSS compiled via `sass` and post-processed with `autoprefixer`.

## How To Start?

### Prerequisites

- **Node.js** `26.6.0` (use [nvm][10] and run `nvm use` in `easycore/hac/resources` — an `.nvmrc` file is provided)
- **Angular CLI** — installed automatically as a local dev dependency; invoke it via `npx ng` or the `npm run` scripts

Install all dependencies:

```console
cd easycore/hac/resources
npm install
```

!!! note
    `easycore/hac/resources` is the base folder for the frontend project. Run all `npm` scripts from that location.

### IDE Configuration

[Visual Studio Code][11] with the [Angular Language Service][12] extension is recommended for template type-checking and component navigation.

## Local Development

There are two ways to run the dev server locally.

### With a live Commerce backend (proxy mode)

The dev server proxies all `/test-context` and `/static` requests to a running Commerce instance. Configure the target host in `proxy.conf.json`, then start:

```console
npm run serve
```

The Angular CLI dev server starts at `http://localhost:4200` with live reload.

### Without a Commerce backend (mock mode)

A standalone mock API server (`mock-api-server.mjs`) mirrors all backend routes using [MSW][14] handlers defined in `src/mocks/handlers.ts`. Start both together with:

```console
npm run serve:mock
```

This compiles the CSS, starts the mock API server on port `4201`, and launches the Angular dev server proxied against it. To add or change mock responses, edit `src/mocks/handlers.ts` and the supporting data files under `src/mocks/data/`.

### Watch mode (build only, no dev server)

To continuously rebuild the bundle so that a running Commerce instance picks up changes via `ywatch`:

```console
npm run watch
```

## Testing

| Command | Runner | Scope |
|---|---|---|
| `npm test` | Jest | Unit tests |
| `npm run test:watch` | Jest | Unit tests in watch mode |
| `npm run test:coverage` | Jest | Unit tests with coverage report |
| `npm run test:vitest` | Vitest | Additional unit tests |
| `npm run test:page` | Playwright | The built page with the answers of the server given by each test. Run `npm run build` before |
| `npm run test:e2e` | Playwright | End-to-end tests |
| `npm run test:all` | Jest + Vitest | Full unit suite with JSON output |

## Access to an action

Each action of the Easy tab is a method of a controller in `easycore/hac/src`. A method that changes something has the annotation `@Secured` with the roles that may use it, see `EasyConsoleRoles`. Without the annotation, each user of the Easy tab can call the method. A user without the role gets the status `403` and a JSON text. Hiding a button in the frontend is not enough.

## Pages, languages and narrow screens

The [README of the frontend][15] says how to add a page with its own address, how to add a language and what a page needs for narrow screens.

## Building for Production

When the UI is ready, build the production bundle and then run `ant all` in SAP Commerce:

```console
# easycore/hac/resources directory
npm run build
# go to $PLATFORMHOME (hybris/bin/platform)
ant all
```

The Angular CLI (`ng build --configuration=production`) compiles and tree-shakes the TypeScript source. Generated JS, MJS chunk files, and compiled CSS are written to `easycore/hac/resources/static`.

## Auto Reload Changes During Development

If you use tanuki-wrapper in project, system should automatically reload tomcat after build, so no need to do any changes.
If you use external Apache Tomcat it is required to allow context reloading, which can be done by `ant` build process.
You can do that by adding to `local.properties`:

```Generic
hac.tomcat60.context.reloadable=true
```

[2]: https://help.sap.com/docs/SAP_COMMERCE/d0224eca81e249cb821f2cdf45a82ace/7854961470a64894af76b8f424c302af.html?locale=en-US&q=yhacext
[3]: https://help.sap.com/docs/SAP_COMMERCE/5c9ea0c629214e42b727bf08800d8dfa/df4994dfb4464ede8ffe61366c9cff5b.html?locale=en-US
[6]: https://angular.dev
[10]: https://github.com/nvm-sh/nvm
[11]: https://code.visualstudio.com
[12]: https://marketplace.visualstudio.com/items?itemName=Angular.ng-template
[14]: https://mswjs.io
[15]: https://github.com/SAP/easy-extension-framework/blob/main/easycore/hac/resources/README.md#pages-and-addresses