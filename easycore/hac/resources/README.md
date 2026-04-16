# Easy HAC - Hybris Administration Console Extension Manager

Modern web interface for managing SAP Hybris Commerce extensions, built with Svelte 5 and TypeScript.

[![Version](https://img.shields.io/badge/version-2604.0.0-blue.svg)](package.json)
[![Svelte](https://img.shields.io/badge/Svelte-5.55.4-orange.svg)](https://svelte.dev)
[![TypeScript](https://img.shields.io/badge/TypeScript-6.0.2-blue.svg)](https://www.typescriptlang.org/)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

---

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Development](#development)
- [Building](#building)
- [Testing](#testing)
- [Deployment](#deployment)
- [Project Structure](#project-structure)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Contributing](#contributing)
- [Troubleshooting](#troubleshooting)

---

## 🎯 Overview

Easy HAC is a modern web application for managing SAP Hybris Commerce extensions through the Hybris Administration Console (HAC). It provides a user-friendly interface for:

- Browsing available extensions from configured repositories
- Installing, updating, and uninstalling extensions
- Monitoring installation events and logs
- Configuring extension parameters through a visual JSON editor

**Integration:** This application is embedded in JSP pages and compiles to Web Components for seamless integration with the Hybris backend.

---

## ✨ Features

- 🚀 **Modern Stack**: Svelte 5 + TypeScript 6 + Webpack 5
- 📦 **Web Components**: Compiles to custom elements for JSP integration
- 🎨 **SAP UI5 Components**: Enterprise-grade UI components
- ♿ **Accessibility**: 100% WCAG compliant with keyboard navigation
- 🔒 **Type Safety**: Full TypeScript coverage
- 📱 **Responsive**: Works on desktop and tablet devices
- 🔄 **Real-time Updates**: Automatic polling for installation status
- 📝 **JSON Configuration**: Visual JSON editor for extension configuration

---

## 🔧 Prerequisites

Before you begin, ensure you have the following installed:

- **Node.js**: v18.x or higher
- **npm**: v9.x or higher
- **SAP Hybris Commerce**: 2011 or higher (for deployment)

Check your versions:
```bash
node --version   # Should be v18.x or higher
npm --version    # Should be v9.x or higher
```

---

## 📦 Installation

### 1. Clone the Repository

```bash
git clone https://github.com/SAP/easy-extension-framework.git
cd easy-extension-framework/easycore/hac/resources
```

### 2. Install Dependencies

```bash
npm install --legacy-peer-deps
```

**Note:** `--legacy-peer-deps` is required due to peer dependency conflicts between ESLint and Babel plugins.

### 3. Verify Installation

```bash
npm run build
```

You should see output ending with:
```
webpack 5.106.2 compiled with 2 warnings in ~5000 ms
```

---

## 💻 Development

### Quick Start

```bash
# Start development server with watch mode
npm run watch
```

This will:
1. Start BrowserSync on `http://localhost:3000`
2. Watch for file changes in `src/`
3. Auto-rebuild and reload browser on changes

### Mock API Development

For local development without a running Hybris backend, use the MSW (Mock Service Worker) mock server:

```bash
# Start development server with mock API responses
npm run watch:mock
```

This will:
1. Start BrowserSync with `index-mock.html` page
2. Enable MSW to intercept API requests
3. Return mock data for all Easy HAC endpoints
4. Provide UI controls to enable/disable mocking

**Features:**
- ✅ Mock all backend endpoints
- ✅ Simulated network delays (300ms)
- ✅ Realistic success/error responses
- ✅ Toggle mocking on/off via UI
- ✅ Test API button to verify mock setup

**Mock Controls (in browser):**
- Click "Enable Mocking" to activate mock responses
- Click "Disable Mocking" to use real backend
- Click "Test API" to verify mock server is running
- Console logging shows intercepted requests

**Files:**
- `src/mocks/` - Mock setup and handlers
  - `browser.ts` - Browser mock setup
  - `node.ts` - Node.js mock setup (for tests)
  - `handlers.ts` - API request handlers
  - `data/` - Mock data (extensions, repositories, events)
- `index-mock.html` - Development page with mock controls
- `static/mockServiceWorker.js` - MSW service worker (auto-generated)

### Development Commands

```bash
# Format code (Prettier)
npm run prettier

# Build JavaScript/TypeScript only
npm run build:js

# Build CSS only
npm run build:css

# Full build (CSS + JS)
npm run build

# Clean build artifacts
npm run clean
```

### File Watching

```bash
# Watch CSS changes
npm run watch:css

# Watch JavaScript/TypeScript changes
npm run watch:js

# Watch everything (CSS + JS + live reload)
npm run watch
```

### Code Formatting

The project uses Prettier for code formatting:

```bash
# Format all source files
npm run prettier
```

**Auto-format on save:** Configure your IDE to run Prettier on save:
- VS Code: Install "Prettier - Code formatter" extension
- Set `"editor.formatOnSave": true` in settings

### Linting

```bash
# Lint CSS/SCSS
npm run css:lint

# ESLint is configured but not in npm scripts
# Run manually if needed:
npx eslint src/
```

---

## 🏗️ Building

### Development Build

```bash
npm run build
```

**Output:**
- `static/bundle.js` (~1.4 MB with source maps)
- `static/css/*.css` (compiled SCSS)

### Production Build

The default build is already optimized for production:
- Minified JavaScript
- Source maps enabled
- CSS autoprefixed
- Code splitting for vendors

**Build output location:**
```
static/
├── bundle.js           # Main application bundle (1.38 MB)
├── bundle.js.map       # Source map
├── 346.bundle.js       # Vendor chunk (UI5 components)
├── 978.bundle.js       # Lazy-loaded chunk
├── 83.bundle.js        # Lazy-loaded chunk
└── css/
    ├── index.css       # Compiled styles
    └── index.css.map   # Source map
```

### Build Configuration

Key files:
- `webpack.config.js` - Webpack configuration
- `tsconfig.json` - TypeScript configuration
- `babel.config.js` - Babel configuration
- `svelte.config.js` - Svelte configuration
- `.prettierrc.json` - Prettier configuration
- `eslint.config.js` - ESLint configuration

---

## 🧪 Testing

### Test Suites

The project includes comprehensive automated tests:

#### Unit Tests (Vitest)

```bash
# Run all unit tests
npm test

# Run with UI
npm run test:ui

# Run once (CI mode)
npm run test:run

# Run with coverage
npm run test:coverage
```

**Test files:**
- `src/utils/http-utils.test.ts` - HTTP utility tests
- `src/stores/extension-store.test.ts` - Extension store tests
- `src/services/**/*.test.ts` - Service layer tests
- `src/ui/**/*.test.ts` - Component tests (limited - see note)

**Current status:** ✅ 36 tests passing, 1 skipped

**Note:** Svelte Web Component tests are limited in jsdom. Use E2E tests for full component testing.

#### E2E Tests (Playwright)

```bash
# Run E2E tests
npm run test:e2e

# Run with UI
npm run test:e2e:ui

# Debug mode
npm run test:e2e:debug

# Run all tests (unit + E2E)
npm run test:all
```

#### Mock Service Worker (MSW)

MSW is integrated with the test suite for API mocking:

- **Browser:** Intercepts requests in development mode
- **Node:** Intercepts requests in Vitest tests
- **Automatic:** Starts/stops with test lifecycle
- **Handlers:** Defined in `src/mocks/handlers.ts`

**Usage in tests:**
```typescript
import { server } from './mocks/node';
import { http, HttpResponse } from 'msw';

// Override a handler for a specific test
server.use(
  http.get('/test-context/easy/repositories', () => {
    return HttpResponse.json([]);
  })
);
```

### Manual Testing

1. **Start the development server:**
   ```bash
   # With real backend
   npm run watch
   
   # With mock API
   npm run watch:mock
   ```

2. **Open in browser:**
   ```
   http://localhost:3000              # Real backend
   http://localhost:3000/index-mock.html  # Mock backend
   ```

3. **Test scenarios:**
   - Repository tab switching
   - Extension installation
   - Event log viewing
   - JSON configuration editor
   - Keyboard navigation
   - Mock API responses (index-mock.html)

---

## 🚀 Deployment

### JSP Integration

The application compiles to Web Components that are embedded in JSP pages:

```jsp
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<!-- Load the compiled bundle -->
<script src='<spring:url value="/static/bundle.js"/>'></script>

<!-- Use Web Components in JSP -->
<easy-hac>
  <repo-tabs></repo-tabs>
</easy-hac>
```

### Available Web Components

| Component | Tag | Purpose |
|-----------|-----|---------|
| EasyHac | `<easy-hac>` | Main container |
| RepoTabs | `<repo-tabs>` | Repository tabs |
| RepoExt | `<repo-ext>` | Extension list |
| EasyInstallWizard | `<easy-installwizard>` | Installation wizard |
| EasyEventDetails | `<easy-event-details>` | Event log viewer |

### Deployment Steps

1. **Build the project:**
   ```bash
   npm run build
   ```

2. **Copy build artifacts to Hybris:**
   ```bash
   # Copy static files
   cp -r static/* ${HYBRIS_HOME}/hybris/bin/custom/easycore/hac/web/webroot/static/
   ```

3. **Restart Hybris server:**
   ```bash
   ${HYBRIS_HOME}/hybris/bin/platform/hybrisserver.sh restart
   ```

4. **Access the HAC:**
   ```
   https://localhost:9002/hac/easy
   ```

### Production Checklist

- [ ] Build succeeds with no errors
- [ ] Static files copied to Hybris webroot
- [ ] CSRF meta tags present in JSP
- [ ] Context path configured correctly
- [ ] All Web Components load successfully
- [ ] Browser console shows no errors
- [ ] Extension installation works end-to-end

---

## 📁 Project Structure

```
easycore/hac/resources/
├── src/                          # Source code
│   ├── main.js                   # Application entry point
│   ├── mocks/                    # MSW mock server setup
│   │   ├── browser.ts            # Browser mock setup
│   │   ├── node.ts               # Node.js mock setup (tests)
│   │   ├── handlers.ts           # API request handlers
│   │   ├── index.ts              # Mock exports
│   │   └── data/                 # Mock data
│   │       ├── extensions.ts     # Extension mock data
│   │       ├── repositories.ts   # Repository mock data
│   │       └── events.ts         # Event mock data
│   ├── utils/                    # Utility functions
│   │   └── http-utils.ts         # HTTP & CSRF utilities
│   ├── services/                 # Backend API services
│   │   ├── common/               # Shared services
│   │   ├── extension/            # Extension management
│   │   ├── installer/            # Installation service
│   │   ├── event/                # Event monitoring
│   │   └── repository/           # Repository management
│   ├── stores/                   # Svelte stores (state)
│   │   ├── extension-store.ts    # Extension state
│   │   └── repository-store.ts   # Repository state
│   ├── ui/                       # Svelte components
│   │   ├── common/               # Shared UI utilities
│   │   ├── easy-tab/             # Main tab component
│   │   ├── repository/           # Repository components
│   │   ├── extension/            # Extension components
│   │   │   ├── components/       # Sub-components
│   │   │   └── wizard/           # Installation wizard
│   │   └── easy-event/           # Event viewer
│   ├── types/                    # TypeScript definitions
│   │   └── json-editor.d.ts      # JSON Editor types
│   └── styles/                   # SCSS styles
│       ├── _colors.scss          # Color variables
│       └── index.scss            # Main stylesheet
├── static/                       # Build output (generated)
│   ├── bundle.js                 # Compiled JavaScript
│   ├── css/                      # Compiled CSS
│   ├── img/                      # Static images
│   └── mockServiceWorker.js      # MSW service worker
├── index-mock.html               # Mock development page
├── vitest.setup.ts               # Vitest test setup
├── vitest.config.ts              # Vitest configuration
├── playwright.config.ts          # Playwright E2E config
├── package.json                  # Dependencies & scripts
├── tsconfig.json                 # TypeScript config
├── webpack.config.js             # Webpack config
├── eslint.config.js              # ESLint config
├── babel.config.js               # Babel config
├── svelte.config.js              # Svelte config
├── .prettierrc.json              # Prettier config
├── .stylelintrc.json             # Stylelint config
├── README.md                     # This file
├── MIGRATION-TO-SVELTE.md        # Svelte migration docs
├── MODERNIZATION-COMPLETE.md     # Package update docs
└── RESTRUCTURING-COMPLETE.md     # Restructuring docs
```

---

## 🛠️ Technology Stack

### Core Framework
- **Svelte 5.55.4** - Reactive UI framework with Web Component compilation
- **TypeScript 6.0.2** - Static typing and modern JavaScript features
- **Webpack 5.106.2** - Module bundler

### UI Components
- **SAP UI5 Web Components 2.21.0** - Enterprise UI library
  - `@ui5/webcomponents` - Core components
  - `@ui5/webcomponents-fiori` - Fiori components
  - `@ui5/webcomponents-icons` - Icon library

### Development Tools
- **Babel 7.29.0** - JavaScript transpiler
- **Sass 1.99.0** - CSS preprocessor
- **PostCSS 8.5.10** - CSS transformations
- **Autoprefixer 10.5.0** - CSS vendor prefixing
- **ESLint 10.2.0** - JavaScript linter
- **Stylelint 17.8.0** - CSS linter
- **Prettier 3.8.3** - Code formatter
- **BrowserSync 3.0.4** - Development server with live reload
- **MSW (Mock Service Worker) 2.13.3** - API mocking for development and testing

### Testing Tools
- **Vitest 4.1.4** - Unit test framework
- **Playwright 1.59.1** - E2E test framework
- **@testing-library/svelte 5.3.1** - Svelte testing utilities
- **happy-dom 20.9.0** - Fast DOM implementation for tests

### Libraries
- **@json-editor/json-editor** - JSON schema editor
- **core-js 3.49.0** - JavaScript polyfills

---

## 🏛️ Architecture

### Component Model

```
┌─────────────────────────────────────────┐
│           JSP Page (Backend)            │
│  ┌───────────────────────────────────┐  │
│  │   <script src="bundle.js">        │  │
│  │   <easy-hac>                      │  │
│  │     <repo-tabs></repo-tabs>       │  │
│  │   </easy-hac>                     │  │
│  └───────────────────────────────────┘  │
└─────────────────────────────────────────┘
              ↓ Loads
┌─────────────────────────────────────────┐
│      Web Components (bundle.js)         │
│  ┌─────────────────────────────────┐   │
│  │  Svelte Components              │   │
│  │  ├─ RepoTabs                    │   │
│  │  ├─ RepoExt                     │   │
│  │  ├─ EasyInstallWizard           │   │
│  │  └─ EasyEventDetails            │   │
│  └─────────────────────────────────┘   │
└─────────────────────────────────────────┘
              ↓ Uses
┌─────────────────────────────────────────┐
│         Services Layer (TS)             │
│  ┌─────────────────────────────────┐   │
│  │  API Services                   │   │
│  │  ├─ EasyExtensionService        │   │
│  │  ├─ EasyInstallerService        │   │
│  │  ├─ EasyEventService            │   │
│  │  └─ RepositoryService           │   │
│  └─────────────────────────────────┘   │
└─────────────────────────────────────────┘
              ↓ Calls
┌─────────────────────────────────────────┐
│        Hybris Backend (Java)            │
│  ┌─────────────────────────────────┐   │
│  │  REST Endpoints                 │   │
│  │  ├─ /easy/extensions             │   │
│  │  ├─ /easy/install                │   │
│  │  ├─ /easy/events                 │   │
│  │  └─ /easy/repositories           │   │
│  └─────────────────────────────────┘   │
└─────────────────────────────────────────┘
```

### State Management

- **Svelte Stores**: Centralized state for extensions and repositories
- **Event-driven**: Custom events for cross-component communication
- **Polling**: Automatic status updates for running installations

### Security

- **CSRF Protection**: Reads tokens from meta tags
- **Input Validation**: JSON schema validation for configurations
- **Access Control**: Relies on Hybris backend authentication

---

## 🤝 Contributing

### Development Workflow

1. **Create a feature branch:**
   ```bash
   git checkout -b feature/your-feature-name
   ```

2. **Make your changes:**
   - Follow existing code style
   - Use TypeScript for all new code
   - Add comments for complex logic

3. **Format code:**
   ```bash
   npm run prettier
   ```

4. **Test locally:**
   ```bash
   npm run build
   ```

5. **Commit changes:**
   ```bash
   git add .
   git commit -m "feat: your feature description"
   ```

6. **Push and create PR:**
   ```bash
   git push origin feature/your-feature-name
   ```

### Coding Standards

- **TypeScript**: All new code must be TypeScript
- **Formatting**: Use Prettier (runs automatically on build)
- **Naming**:
  - Components: PascalCase (`RepoTabs.svelte`)
  - Files: kebab-case (`easy-extension-service.ts`)
  - Variables: camelCase (`extensionStore`)
- **Comments**: Document complex logic and public APIs
- **Accessibility**: All interactive elements must support keyboard navigation

### Git Commit Messages

Follow [Conventional Commits](https://www.conventionalcommits.org/):

- `feat:` New feature
- `fix:` Bug fix
- `docs:` Documentation changes
- `style:` Code style changes (formatting)
- `refactor:` Code refactoring
- `test:` Adding tests
- `chore:` Build process or dependency updates

---

## 🐛 Troubleshooting

### Build Issues

#### Error: "Cannot find module"
```bash
# Clean install dependencies
rm -rf node_modules package-lock.json
npm install --legacy-peer-deps
```

#### Error: "TypeScript emitted no output"
- Check `tsconfig.json` doesn't have `"noEmit": true`
- Verify TypeScript files have correct syntax

#### Warning: "Bundle size exceeds limit"
- This is expected for enterprise apps
- Bundle is optimized and code-split
- Safe to ignore unless it impacts load time

### Development Server Issues

#### Port 3000 already in use
```bash
# Kill the process using port 3000
lsof -ti:3000 | xargs kill -9

# Or use a different port in bs.config.js
```

#### Changes not reflecting
```bash
# Hard restart watch mode
npm run watch

# Clear browser cache (Cmd+Shift+R / Ctrl+Shift+F5)
```

### Runtime Issues

#### Web Components not loading
- Check browser console for errors
- Verify `bundle.js` is loaded correctly
- Check CSRF meta tags are present in JSP

#### "Failed to fetch" errors
- Verify Hybris backend is running
- Check CORS configuration
- Verify context path is correct

### IDE Issues

#### TypeScript errors in IDE but build succeeds
- Restart TypeScript server: `Cmd/Ctrl + Shift + P` → "TypeScript: Restart TS Server"
- Check `tsconfig.json` is in project root
- Verify IDE is using project TypeScript version

---

## 📚 Additional Documentation

- [MIGRATION-TO-SVELTE.md](MIGRATION-TO-SVELTE.md) - Details of the Svelte migration
- [MODERNIZATION-COMPLETE.md](MODERNIZATION-COMPLETE.md) - Package updates and deprecation fixes
- [RESTRUCTURING-COMPLETE.md](RESTRUCTURING-COMPLETE.md) - Project structure changes

---

## 📄 License

MIT License - see [LICENSE](LICENSE) for details

---

## 🙋 Support

For questions or issues:
1. Check this README and additional documentation
2. Search [GitHub Issues](https://github.com/SAP/easy-extension-framework/issues)
3. Create a new issue with:
   - Clear description
   - Steps to reproduce
   - Expected vs actual behavior
   - Environment details (Node version, OS, etc.)

---

## 🎉 Acknowledgments

Built with ❤️ by SAP SE using:
- [Svelte](https://svelte.dev) - Reactive UI framework
- [TypeScript](https://www.typescriptlang.org) - Type safety
- [SAP UI5 Web Components](https://sap.github.io/ui5-webcomponents/) - Enterprise UI

---

**Version:** 2604.0.0 (April 2026)
