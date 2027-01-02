# Easy HAC — SAP Commerce Administration Console Easy Extension Manager

Modern web interface for managing SAP Commerce Easy Extensions, built with Angular 21 and TypeScript.

[![Version](https://img.shields.io/badge/version-2604.0.0-blue.svg)](package.json)
[![Angular](https://img.shields.io/badge/Angular-21-red.svg)](https://angular.dev)
[![TypeScript](https://img.shields.io/badge/TypeScript-6-blue.svg)](https://www.typescriptlang.org/)

---

## Table of Contents

- [Overview](#overview)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Building](#building)
- [Development](#development)
- [Testing](#testing)
- [Mock Development](#mock-development)
- [Project Structure](#project-structure)
- [Architecture](#architecture)
- [Developing New Components](#developing-new-components)
- [Deployment](#deployment)
- [Troubleshooting](#troubleshooting)

---

## Overview

Easy HAC is a standalone Angular application embedded in Hybris Administration Console (HAC) JSP pages. It compiles Angular components to standard Web Custom Elements for seamless JSP integration.

**Capabilities:**
- Browse extensions from configured repositories
- Install, update, and uninstall extensions
- Monitor installation events and logs
- Configure extensions via a visual JSON schema editor

---

## Prerequisites

- **Node.js** v18 or higher
- **npm** v9 or higher

```bash
node --version   # v18+
npm --version    # v9+
```

---

## Installation

```bash
npm install
```

---

## Building

### Development build (with watch)

```bash
npm run watch
```

Runs `ng build --watch --configuration=development`. Output is written to `static/`.

### Production build

```bash
npm run build
```

Runs SCSS compilation then `ng build --configuration=production`. Output:

```
static/
├── bundle.js              # Main application bundle
├── *.js                   # Code-split chunks
└── css/
    └── index.css          # Compiled stylesheet
```

### Build steps independently

```bash
npm run build:css   # Lint + compile SCSS + autoprefixer
npm run build:js    # ng build --configuration=production only
```

### Code formatting

```bash
npm run prettier   # Format all src/**/*.{ts,scss,html}
```

---

## Development

### Dev server

```bash
npm run serve
```

Starts the Angular dev server (`ng serve`) on `http://localhost:4200`.

### Dev server with mock API

```bash
npm run serve:mock
```

Also starts the Angular dev server. Navigate to `index-mock.html` and activate MSW from the UI (see [Mock Development](#mock-development)).

---

## Testing

The project uses two test runners targeting different file patterns:

| Runner | Files | Command | Count |
|--------|-------|---------|-------|
| **Jest** (jest-preset-angular) | `*.spec.ts` | `npm test` | 187 tests, 21 suites |
| **Vitest** | `*.test.ts` | `npm run test:vitest` | 16 tests, 3 files |

### Run Jest tests (Angular component & service tests)

```bash
npm test                  # Run once
npm run test:watch        # Watch mode
npm run test:coverage     # With coverage report (outputs to coverage/)
```

Jest uses `jsdom` + `jest-preset-angular` with Zone.js. Test setup (`src/test-setup.ts`) automatically mocks CSRF meta tags and the context path.

### Run Vitest tests (utility & service unit tests)

```bash
npm run test:vitest       # Run once
npm run test:vitest:ui    # Open Vitest browser UI
```

Vitest uses `happy-dom` and runs without Zone.js. Setup is in `vitest.setup.ts`.

### Run all tests with combined summary

```bash
npm run test:all
```

Runs Jest + Vitest, writes results to `.test-results/`, then prints a combined pass/fail table via `test-summary.js`.

### Run all tests including E2E

```bash
npm run test:all:e2e
```

### Page tests (Playwright)

```bash
npm run build && npm run test:page
```

The tests in `tests/page/` load the built `static/main.js` in Chromium. Each test gives the answers of the server, so no server is needed.

### E2E tests (Playwright)

```bash
npm run test:e2e          # Run headless
npm run test:e2e:ui       # Open Playwright UI
npm run test:e2e:debug    # Debug mode
```

E2E tests are in `tests/e2e/` and require the dev server to be running.

---

## Mock Development

Easy HAC uses [MSW (Mock Service Worker)](https://mswjs.io/) to intercept backend API calls locally without a running Hybris instance.

### Browser mocking

1. Start the dev server in mock mode:
   ```bash
   npm run serve:mock
   ```

2. Open `http://localhost:4200/` — MSW starts automatically and intercepts all API requests.

All requests to `/test-context/easy/*` are intercepted and served from mock data in `src/mocks/data/`.

### Mock files

```
src/mocks/
├── browser.ts          # MSW browser worker setup (startMocking, enableMocking, etc.)
├── node.ts             # MSW Node server setup (used by Vitest tests)
├── handlers.ts         # API request handlers (GET/POST interceptors)
├── index.ts            # Barrel export
└── data/
    ├── extensions.ts   # Mock extension data
    ├── repositories.ts # Mock repository data
    └── events.ts       # Mock event data
```

### Mocking in Vitest tests

`src/mocks/node.ts` exports a `setupMocking()` helper that registers `beforeAll` / `afterEach` / `afterAll` MSW lifecycle hooks:

```typescript
import { setupMocking } from '../../mocks/node';

describe('MyService', () => {
  setupMocking(); // starts/resets/closes the MSW server automatically

  it('should fetch data', async () => { ... });
});
```

**Override a handler for a single test:**

```typescript
import { server } from '../../mocks/node';
import { http, HttpResponse } from 'msw';

it('handles empty list', async () => {
  server.use(
    http.get('/test-context/easy/extensions', () => HttpResponse.json([]))
  );
  // test code...
});
```

---

## Project Structure

```
src/
├── main.ts                     # Entry point — bootstraps Angular app, registers Web Components
├── test-setup.ts               # Jest global setup (Zone.js, CSRF mocks, context path)
├── app/
│   ├── constants/
│   │   ├── event-names.ts      # AppEvent — custom DOM event name constants
│   │   └── index.ts
│   ├── models/
│   │   ├── extension.model.ts  # Extension interface
│   │   └── index.ts
│   ├── components/             # Angular standalone components (compiled to Web Components)
│   │   ├── easy-hac/           # <easy-hac> — navigation, heading and content of a page
│   │   ├── extensions/         # Page with the extensions of all repositories
│   │   ├── extension-details/  # Dialog of the extension in the address
│   │   ├── repo-tabs/          # <repo-tabs> — repository tab switcher
│   │   ├── repo-ext/           # <repo-ext> — extension list for one repository
│   │   ├── extension-table/    # Extension data table (paginated, 10 per page)
│   │   ├── extension-row/      # Single extension row
│   │   ├── easy-install-wizard/# <easy-installwizard> — JSON schema install dialog
│   │   ├── easy-event-details/ # <easy-event-details> — event log viewer
│   │   │   ├── event-summary-panel/   # Event metadata table
│   │   │   ├── cluster-log-panel/     # Node type tabs
│   │   │   ├── node-log-detail/       # Per-node event info
│   │   │   └── task-log-tabs/         # Task execution logs
│   │   └── index.ts
│   ├── i18n/                   # Internationalization
│   │   ├── en.ts               # English translations (default locale)
│   │   ├── translation.service.ts  # TranslationService — key lookup + interpolation
│   │   ├── translate.pipe.ts   # TranslatePipe — {{ 'key' | translate }}
│   │   ├── time.pipe.ts        # TimePipe — {{ date | time }}
│   │   ├── languages.ts        # Languages that have a file in src/i18n
│   │   └── index.ts
│   ├── services/               # Injectable Angular services
│   │   ├── common/             # BaseService, EasyHacApiService
│   │   ├── event/              # EasyEventService
│   │   ├── extension/          # EasyExtensionService
│   │   ├── installer/          # EasyInstallerService, InstallerEventType
│   │   ├── repository/         # RepositoryService
│   │   ├── service.factory.ts  # Non-Angular singleton (used in Vitest tests)
│   │   └── index.ts
│   ├── stores/
│   │   ├── extension-store.service.ts  # RxJS BehaviorSubject — extension state per repo
│   │   └── index.ts
│   ├── ui/
│   │   ├── ui.types.ts         # EventStatus, DesignType, ProgressValueState, TaskName
│   │   ├── ui.constants.ts     # Status → design/color/icon mapping objects
│   │   ├── ui.constants.spec.ts
│   │   └── index.ts
│   └── utils/
│       ├── http.util.ts        # getCSRFHeaders(), getContextPath()
│       ├── error.util.ts       # handleApiError()
│       ├── notification.util.ts# notifyResponse(), notifySuccess()
│       ├── logger.util.ts      # createLogger(name) — scoped debug logger
│       └── index.ts
├── mocks/                      # MSW mock server (see Mock Development)
├── test-utils/                 # Shared test helpers and fixtures
└── types/
    └── json-editor.d.ts        # Type declarations for @json-editor/json-editor
```

---

## Architecture

### Web Component registration

`main.ts` creates a single Angular application and registers each Angular component as a browser-native custom element using `@angular/elements`:

```typescript
const app = await createApplication({ providers: [] });

customElements.define('easy-hac',           createCustomElement(EasyHacComponent,          { injector: app.injector }));
customElements.define('repo-tabs',          createCustomElement(RepoTabsComponent,         { injector: app.injector }));
customElements.define('repo-ext',           createCustomElement(RepoExtComponent,          { injector: app.injector }));
customElements.define('easy-installwizard', createCustomElement(EasyInstallWizardComponent,{ injector: app.injector }));
customElements.define('easy-event-details', createCustomElement(EasyEventDetailsComponent, { injector: app.injector }));
```

All components are **standalone** — no `NgModule` is needed. Angular's `inject()` is used throughout (no constructor injection).

### Cross-component communication

Components are independent custom elements and cannot use `@Output()` across element boundaries. They communicate via DOM events defined in `src/app/constants/event-names.ts`:

```typescript
export const AppEvent = {
  INSTALL_WIZARD_OPEN: 'easy-installwizard-open',   // ExtensionRow → EasyInstallWizard
  EVENT_DETAILS_OPEN:  'open-easy-event-details',   // ExtensionRow → EasyEventDetails
  EXTENSION_REFRESH:   'easy-refresh-extension',    // EasyInstallWizard → RepoExt
} as const;
```

**Dispatch:**
```typescript
document.dispatchEvent(new CustomEvent(AppEvent.INSTALL_WIZARD_OPEN, { detail: { ... } }));
```

**Subscribe (with cleanup):**
```typescript
private readonly openHandler = (e: Event) => { /* ... */ };

ngOnInit()    { document.addEventListener(AppEvent.INSTALL_WIZARD_OPEN, this.openHandler); }
ngOnDestroy() { document.removeEventListener(AppEvent.INSTALL_WIZARD_OPEN, this.openHandler); }
```

### State management

```mermaid
flowchart LR
    API["Backend API"] -->|fetch| SVC["EasyExtensionService"]
    SVC -->|setExtensions| STORE["ExtensionStoreService<br/>BehaviorSubject of Extension"]
    STORE -->|extensions$| RE["RepoExtComponent\nasync pipe"]
    RE -->|rows| ET["ExtensionTableComponent"]
    EIW["EasyInstallWizardComponent"] -->|EXTENSION_REFRESH event| RE
    RE -->|reload| SVC
```

`ExtensionStoreService` is `providedIn: 'root'` and shared across all component instances. `RepoExtComponent` uses `combineLatest` to merge the store stream with a local filter subject, so the displayed list updates reactively on both data changes and filter input.

### Service layer

```mermaid
classDiagram
    class BaseService {
        #easyHacApiService: EasyHacApiService
    }
    class EasyHacApiService {
        +get(url, headers)
        +post(url, headers, body)
        +postEntity(url, headers, entity)
    }
    class EasyExtensionService {
        +getExtensionsForRepository(code, ctx, headers)
    }
    class EasyInstallerService {
        +installExtension(...)
        +uninstallExtension(...)
        +reloadExtension(...)
    }
    class EasyEventService {
        +getEvents(ctx, headers)
        +getEventDetails(id, ctx, headers)
    }
    class RepositoryService {
        +getRepositories(ctx, headers)
    }

    BaseService <|-- EasyExtensionService
    BaseService <|-- EasyInstallerService
    BaseService <|-- EasyEventService
    BaseService <|-- RepositoryService
    BaseService --> EasyHacApiService
```

### Security

- **CSRF**: `getCSRFHeaders()` reads `_csrf` and `_csrf_header` from `<meta>` tags injected by the JSP page. Every mutating request includes these headers.
- **Input validation**: Extension configuration is validated against a JSON schema by `@json-editor/json-editor` before submission.
- **Auth**: Session authentication is delegated entirely to the Hybris backend.

### Internationalization (i18n)

The page shows the first language of the browser that it has texts for. What a language does not have is shown in English. Dates and numbers follow the same language.

```mermaid
flowchart LR
    EN["en.ts<br/>English translations"] --> TS["TranslationService<br/>translate(key, params)"]
    OTHER["src/i18n/&lt;language&gt;.json<br/>loaded at the start"] -.-> TS
    TS --> PIPE["TranslatePipe<br/>{{ 'key' | translate }}"]
    PIPE --> TPL["Component Templates"]
    TS --> COMP["Component Classes<br/>(programmatic usage)"]
```

**Translation file structure** (`src/app/i18n/en.ts`):

```typescript
export const EN_TRANSLATIONS: Record<string, string> = {
  'common.close': 'Close',
  'extensionTable.name': 'Name',
  'extensionRow.installVersion': 'Install version {version}@{revision}',
  // ...
};
```

**Usage in templates:**
```html
<span>{{ 'extensionTable.name' | translate }}</span>
<ui5-button [tooltip]="'common.close' | translate">{{ 'common.close' | translate }}</ui5-button>
```

**Usage in TypeScript (with parameter interpolation):**
```typescript
private readonly translationService = inject(TranslationService);

get tooltip(): string {
  return this.translationService.translate('extensionRow.installVersion', {
    version: '2.0.0',
    revision: '5',
  });
  // → "Install version 2.0.0@5"
}
```

**Adding a language**, for example German:

1. Write `src/i18n/de.json` with the keys of `en.ts`. Keep the names in braces, such as `{version}`:

    ```json
    {
      "common.close": "Schließen"
    }
    ```

2. Add `'de'` to `LANGUAGES` in `src/app/i18n/languages.ts`.
3. Run `npm run build`. It copies the file to `static/i18n/`.

Show times with the pipe `time` or with `TranslationService.formatTime()`, and give numbers to `translate()` as numbers.

### Pages and addresses

`/easyhac/extensions/` and `/easyhac/repositories/` are pages of the server. Both use `jsp/easy.jsp`, which starts the app with the name of the page: `<easy-hac page="extensions">`. To add a page:

1. Add a method for its address to a controller and the page to `easycore-tab-config.json`, with the roles that may open it.
2. Add its name to `PageName` and to `PAGES` in `easy-hac.component.ts`, and its texts `page.<name>` and `page.<name>.about` to `en.ts`.

What a page shows is in the query of its address: `repository`, `search` and `extension` (`<repository>/<id>`). Read and change it only with `PageAddressService`, so that a reload, a copied link and the buttons of the browser show the same. The values can be anything that somebody has written into a link: compare them, show them as text and never write them as HTML.

### Narrow screens

Below 800 pixels a row of the list is a block, buttons are at least 44 pixels high and dialogs fill the screen. The rules are in `src/styles/_pages.scss`. A new dialog needs `[stretch]="screen.narrow()"` with `ScreenService`.

---

## Developing New Components

### When to add a new component

Add a new Angular component when you need:
- a new **panel or dialog** that must be independently embedded in a JSP page as a custom element
- a **reusable sub-component** used by two or more existing components

For display-only sub-components used in a single place, add them inside the parent's component folder rather than as a top-level entry.

### Step 1 — Scaffold the files

Create a folder under `src/app/components/` following the `kebab-case` naming convention:

```
src/app/components/
└── my-feature/
    ├── my-feature.component.ts
    ├── my-feature.component.html
    └── my-feature.component.spec.ts
```

### Step 2 — Write the component

Use the established pattern: standalone, `ViewEncapsulation.None`, `CUSTOM_ELEMENTS_SCHEMA`, all DI via `inject()`:

```typescript
import {
  Component, OnInit, OnDestroy,
  ChangeDetectorRef, ViewEncapsulation, CUSTOM_ELEMENTS_SCHEMA, inject,
} from '@angular/core';
import { SomeService } from '../../services';
import { createLogger } from '../../utils';
import { AppEvent } from '../../constants';

@Component({
  selector: 'app-my-feature',
  standalone: true,
  imports: [ /* child components, AsyncPipe, etc. */ ],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './my-feature.component.html',
})
export class MyFeatureComponent implements OnInit, OnDestroy {
  private readonly someService = inject(SomeService);
  private readonly cdr = inject(ChangeDetectorRef);
  private logger = createLogger('MyFeature');

  ngOnInit(): void {
    this.logger.debug('Initialised');
    // subscribe to events if needed
    document.addEventListener(AppEvent.SOME_EVENT, this.handler);
  }

  ngOnDestroy(): void {
    document.removeEventListener(AppEvent.SOME_EVENT, this.handler);
  }

  private readonly handler = (e: Event) => {
    const detail = (e as CustomEvent).detail;
    this.logger.debug('Received event', detail);
    this.cdr.detectChanges();
  };
}
```

Key rules:
- Always call `createLogger()` inside `ngOnInit()` (not as a field initializer) when you need `@Input()` values in the log prefix.
- Bind event handler callbacks with `.bind(this)` or as arrow function class fields so `removeEventListener` works correctly.
- Call `this.cdr.detectChanges()` after any async state update (the app runs with `ViewEncapsulation.None` outside the Angular zone by default).

### Step 3 — Register as a Web Component (if top-level)

If the component needs to be addressable from a JSP page, register it in `main.ts`:

```typescript
import { MyFeatureComponent } from './app/components';

customElements.define('my-feature', createCustomElement(MyFeatureComponent, { injector: app.injector }));
```

Then add it to the components barrel `src/app/components/index.ts`:

```typescript
export { MyFeatureComponent } from './my-feature/my-feature.component';
```

### Step 4 — Add a new cross-component event (if needed)

Add the event name to `src/app/constants/event-names.ts`:

```typescript
export const AppEvent = {
  // ... existing events
  MY_NEW_EVENT: 'easy-my-new-event',
} as const;
```

Never use magic strings for event names directly in component code.

### Step 5 — Write the spec

Use `TestBed` + `ComponentFixture` following the existing pattern:

```typescript
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MyFeatureComponent } from './my-feature.component';
import { SomeService } from '../../services';

describe('MyFeatureComponent', () => {
  let component: MyFeatureComponent;
  let fixture: ComponentFixture<MyFeatureComponent>;
  let someServiceSpy: jest.SpyInstance;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MyFeatureComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(MyFeatureComponent);
    component = fixture.componentInstance;
    someServiceSpy = jest
      .spyOn(TestBed.inject(SomeService), 'someMethod')
      .mockResolvedValue({ /* mock data */ });
    fixture.detectChanges();
  });

  afterEach(() => {
    jest.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it('should create', () => expect(component).toBeTruthy());

  it('should call someMethod on init', () => {
    expect(someServiceSpy).toHaveBeenCalled();
  });
});
```

Spec files (`*.spec.ts`) are run by Jest. Use `jest.spyOn` for service mocking. Use `createMockExtension()` / `createMockExtensions()` from `test-utils` for Extension fixture data.

### Step 6 — Add a service (if needed)

Place it in the appropriate subdirectory under `src/app/services/` and export it from the subdirectory barrel:

```typescript
// src/app/services/my-domain/my-domain.service.ts
import { Injectable } from '@angular/core';
import { BaseService } from '../common';

@Injectable({ providedIn: 'root' })
export class MyDomainService extends BaseService {
  fetchSomething(context: string, headers: Headers) {
    return this.easyHacApiService.get(`${context}/easyhac/something`, headers);
  }
}
```

```typescript
// src/app/services/my-domain/index.ts
export { MyDomainService } from './my-domain.service';
```

Then add it to the top-level `src/app/services/index.ts`:

```typescript
export { MyDomainService } from './my-domain';
```

### Naming conventions

| Artefact | Pattern | Example |
|---|---|---|
| Component file | `kebab-case.component.ts` | `my-feature.component.ts` |
| Component class | `PascalCaseComponent` | `MyFeatureComponent` |
| Custom element tag | `kebab-case` | `<my-feature>` |
| Service file | `kebab-case.service.ts` | `my-domain.service.ts` |
| Service class | `PascalCaseService` | `MyDomainService` |
| Spec file | `kebab-case.component.spec.ts` | `my-feature.component.spec.ts` |
| Type file | `kebab-case.types.ts` | `installer-event.types.ts` |
| Constants file | `kebab-case.constants.ts` | `ui.constants.ts` |

---

## Deployment

1. Build the project:
   ```bash
   npm run build
   ```

2. Copy `static/` to the Hybris webroot:
   ```bash
   cp -r static/* ${HYBRIS_HOME}/hybris/bin/custom/easycore/hac/web/webroot/static/
   ```

3. Ensure the JSP page loads the bundle and provides the required meta tags:
   ```html
   <meta name="_csrf_header" content="${_csrf.headerName}">
   <meta name="_csrf" content="${_csrf.token}">
   <div id="contextPathHolder" data-contextPath="${contextPath}"></div>

   <script src="${contextPath}/static/bundle.js"></script>

   <easy-hac></easy-hac>
   <repo-tabs></repo-tabs>
   ```

4. Restart the Hybris server and open `https://localhost:9002/hac/easy`.

---

## Troubleshooting

### Build fails — "Cannot find module"
```bash
rm -rf node_modules package-lock.json
npm install
```

### Port 4200 already in use
```bash
lsof -ti:4200 | xargs kill -9
```

### TypeScript errors in IDE but build succeeds
Restart the TS server: `Cmd/Ctrl + Shift + P` → **TypeScript: Restart TS Server**. Make sure the IDE is using the workspace TypeScript version from `node_modules/typescript`.

### MSW service worker not intercepting requests
- Open DevTools → Application → Service Workers and verify `mockServiceWorker.js` is registered.
- Confirm `static/mockServiceWorker.js` exists (it is committed to the repo).
- Confirm `localStorage.getItem('msw:enabled')` is `'true'` in the browser console.

### Jest and Vitest running the wrong files
- Jest only picks up `*.spec.ts` (configured in `jest.config.ts` via `testMatch`).
- Vitest only picks up `*.test.ts` (configured in `vitest.config.ts`).
- Never mix `.spec.ts` and `.test.ts` for the same subject.

---

**Version:** 2604.0.0 (May 2026)


---
