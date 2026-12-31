# How to Document

This guide explains how to contribute documentation changes to the Easy Extension Framework — covering local setup, editing pages, testing your changes, and submitting a pull request.

## Overview

Documentation is written in Markdown and built with [MkDocs](https://www.mkdocs.org/) using the [Material for MkDocs](https://squidfunk.github.io/mkdocs-material/) theme. All documentation source files live in the `docs/` directory of the repository. The navigation structure is defined in `mkdocs.yml`.

## Prerequisites

- Python 3.9 or higher
- `pip`
- Git

## Local Setup

### 1. Clone the repository

```shell
git clone https://github.com/SAP/easy-extension-framework.git
cd easy-extension-framework
```

### 2. Install dependencies

```shell
pip install -r requirements.txt
```

### 3. Start the local preview server

```shell
MKDOCS_LOCAL=1 mkdocs serve
```

Open `http://127.0.0.1:8000/` in your browser. The server watches for file changes and reloads automatically — you do not need to restart it when editing content.

If port 8000 is already in use, specify a different port with the `-a` flag:

```shell
MKDOCS_LOCAL=1 mkdocs serve -a 127.0.0.1:8001
```

Replace `8001` with any available port number.

!!! tip
    Always use `MKDOCS_LOCAL=1` when running locally. Without it, asset paths are resolved against the production URL and some resources may not load correctly.

---

## Project Structure

```
docs/
├── index.md                        ← Overview / home page
├── getting-started/                ← Getting started guides
├── developer-guide/                ← Developer guides
│   └── ide-setup/                  ← IDE setup (Eclipse, IntelliJ)
├── building-blocks/                ← Module documentation
│   ├── easy-core/
│   ├── easy-rest/
│   ├── easy-type/
│   └── easy-backoffice.md
├── contributor-guide/              ← Contribution guides (this section)
└── assets/
    ├── images/                     ← Images referenced in docs
    ├── css/extra.css               ← Custom CSS
    └── js/copyright.js             ← Copyright year script
```

---

## Modifying an Existing Page

1. Find the `.md` file under `docs/` that corresponds to the page you want to change.
2. Open it in your editor and make your changes.
3. Save the file — the local preview server reloads automatically.
4. Review the rendered output at `http://127.0.0.1:8000/`.

!!! warning "Do not change mkdocs.yml for edits to existing pages"
    Modifying the content of an existing page does not require any changes to `mkdocs.yml`. Only structural changes (adding, moving, or removing pages) require updating the nav.

---

## Adding a New Page

### Add a page to an existing section

1. Create a new `.md` file in the appropriate subdirectory under `docs/`:
   ```shell
   touch docs/building-blocks/easy-core/my-new-topic.md
   ```
2. Add your content to the file.
3. Register the page in the `nav:` section of `mkdocs.yml` in the correct position:
   ```yaml
   - Easy Core:
       - building-blocks/easy-core/index.md
       - building-blocks/easy-core/my-new-topic.md   # ← add here
   ```
4. Verify the page appears in the sidebar and renders correctly.

### Add a new section

1. Create a subdirectory and an `index.md` inside it — the `index.md` becomes the section landing page:
   ```shell
   mkdir docs/building-blocks/easy-new-module
   touch docs/building-blocks/easy-new-module/index.md
   ```
2. Add child pages as needed.
3. Register the section and its pages in `mkdocs.yml`:
   ```yaml
   - Easy New Module:
       - building-blocks/easy-new-module/index.md
       - building-blocks/easy-new-module/getting-started.md
   ```

### Add images

Place image files in `docs/assets/images/` and reference them using a relative path from the page:

```markdown
![Alt text](../../assets/images/my-screenshot.png)
```

The number of `../` steps depends on how deeply nested the page is. A page at `docs/building-blocks/easy-core/my-page.md` needs `../../../assets/images/`.

---

## Deleting a Page

1. Delete the `.md` file from `docs/`.
2. Remove its entry from `nav:` in `mkdocs.yml`.
3. Search for any internal links pointing to the deleted page and update or remove them:
   ```shell
   grep -r "my-deleted-page.md" docs/
   ```
4. Run the local preview server and verify there are no broken links reported in the console output.

!!! warning
    Removing a page that other pages link to will cause build warnings and broken links. Always check for references before deleting.

---

## Testing Documentation Locally

### Run the live preview

```shell
MKDOCS_LOCAL=1 mkdocs serve
```

If port 8000 is busy, use a different port:

```shell
MKDOCS_LOCAL=1 mkdocs serve -a 127.0.0.1:8001
```

Check the terminal output for warnings such as:

- `contains a link 'page.md', but the target is not found` — broken internal link
- `is included in the 'nav' configuration, which is not found` — nav entry points to a missing file
- `is not included in the "nav" configuration` — file exists but is not in the nav

Fix all warnings before submitting a pull request.

### Run a strict build

A strict build treats all warnings as errors and gives a clear pass/fail result:

```shell
MKDOCS_LOCAL=1 mkdocs build --strict
```

If the command exits cleanly with `Documentation built in X seconds` and no warnings, the documentation is ready to submit.

### Check specific things

| What to check | How |
|---|---|
| Page renders correctly | Open `http://127.0.0.1:8000/` and navigate to the page |
| Nav entry is correct | Confirm the page appears in the correct sidebar position |
| Internal links work | Click every link on the page and verify they navigate correctly |
| Images load | Check that all images display without broken image icons |
| Code blocks render | Confirm syntax highlighting and copy button work |
| Diagrams render | Mermaid diagrams should display as graphics, not raw text |

---

## Writing Guidelines

### Admonitions

Use admonitions to highlight important information:

```markdown
!!! note
    Use this for supplementary information.

!!! tip
    Use this for helpful suggestions.

!!! warning
    Use this for important cautions.
```

### Collapsible code blocks

Use collapsible blocks for long code examples that are optional reading:

````markdown
??? example "EasyBeans.groovy"
    ```groovy
    easyCoreBeans {
        myService(MyService)
    }
    ```
````

### Content tabs

Use tabs to present the same concept in multiple formats:

```markdown
=== "Backoffice"
    Configure via the Backoffice UI...

=== "ImpEx"
    Configure via ImpEx import...
```

### Diagrams

Use Mermaid for flowcharts and architecture diagrams instead of image files where possible:

````markdown
```mermaid
flowchart TD
    A[Start] --> B{Decision}
    B -->|Yes| C[Action]
    B -->|No| D[Other action]
```
````

### Cross-links

Link to other pages using relative paths to their `.md` file:

```markdown
[Easy Core](../building-blocks/easy-core/index.md)
[Installation Tasks](installation-tasks.md)
```

---

## Submitting Documentation Changes

1. Create a branch from `main`:
   ```shell
   git checkout -b docs/describe-your-change
   ```
2. Make your changes and verify locally:
   ```shell
   MKDOCS_LOCAL=1 mkdocs build --strict
   ```
3. Commit and push your branch:
   ```shell
   git add docs/ mkdocs.yml
   git commit -m "docs: describe what changed and why"
   git push origin docs/describe-your-change
   ```
4. Open a Pull Request against `main` on GitHub.
5. In the PR description, explain what was changed and include a screenshot or URL if relevant.

!!! note
    Publishing the documentation to the live site is handled by the project admin and happens automatically on release creation. Create a pull request with your changes — once it is reviewed and approved, it will be merged into `main`.

    To publish a release again, the project admin runs the workflow **Build documentation** from the **Actions** tab with the tag of the release. The list of versions is kept on the branch `gh-pages`, there is no file for it in `main`. The version list is therefore not shown in the local preview.
