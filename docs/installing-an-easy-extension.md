# Installing an Easy Extension

The term ***Install*** refers to the onboarding of the code and configurations from the easy extension into your SAP Commerce Cloud runtime. Once installed, the extension's Groovy classes, Spring beans, properties, and data are active and available to the platform.

## Installation Task Chain

An installation executes the following tasks in sequence:

*Table 1 — Installation tasks and their applicability.*

| # | Task | Master Node | Other Nodes | Local Repository |
|---|---|:---:|:---:|:---:|
| 1 | Copy Extension | ✔ | — | — |
| 2 | Load Properties | ✔ | ✔ | ✔ |
| 3 | Load Type Models | ✔ | ✔ | ✔ |
| 4 | Load Easy Types | ✔ | ✔ | ✔ |
| 5 | Load Beans | ✔ | ✔ | ✔ |
| 6 | ImpEx Import | ✔ | — | ✔ |
| 7 | Load Init Script | ✔ | ✔ | ✔ |
| 8 | Synchronize with Blob Storage | ✔ | ✔ | — |
| 9 | Version Update | ✔ | — | ✔ |
| 10 | Update Backoffice Configuration | ✔ | ✔ | ✔ |

In a cluster, the other nodes start after the master node is done. If a task fails on the master node, the installation ends there and the other nodes do nothing.

```mermaid
%%{init: {'themeVariables': {'fontSize': '18px'}, 'flowchart': {'nodeSpacing': 55, 'rankSpacing': 75}}}%%
flowchart TD
	START(( )) --> COPY[Copy Extension]
	COPY --> PROPS[Load Properties]
	PROPS --> MODELS[Load Type Models]
	MODELS --> TYPES[Load Easy Types]
	TYPES --> BEANS[Load Beans]
	BEANS --> IMPEX[ImpEx Import]
	IMPEX --> INIT[Load Init Script]
	INIT --> SYNC_GW{Blob Storage<br/>enabled?}

	SYNC_GW -- Yes --> NODE_GW{Master or<br/>integration node?}
	NODE_GW -- Yes --> FORWARD[Forward Sync to<br/>Blob Storage]
	NODE_GW -- No --> BACKWARD[Backward Sync from<br/>Blob Storage]
	SYNC_GW -- No --> VERSION[Version Update]
	FORWARD --> VERSION
	BACKWARD --> VERSION

	VERSION --> BACKOFFICE[Update Backoffice<br/>Configuration]
	BACKOFFICE --> END(( ))

	style START fill:#000,color:#000,stroke:#000
	style END fill:#000,color:#000,stroke:#000,stroke-width:4px
	style SYNC_GW fill:#fff,stroke:#000,font-size:18px
	style NODE_GW fill:#fff,stroke:#000,font-size:18px
	style COPY fill:#ddeeff,stroke:#336699,font-size:18px
	style PROPS fill:#ddeeff,stroke:#336699,font-size:18px
	style MODELS fill:#ddeeff,stroke:#336699,font-size:18px
	style TYPES fill:#ddeeff,stroke:#336699,font-size:18px
	style BEANS fill:#ddeeff,stroke:#336699,font-size:18px
	style IMPEX fill:#ddeeff,stroke:#336699,font-size:18px
	style INIT fill:#ddeeff,stroke:#336699,font-size:18px
	style FORWARD fill:#ddeeff,stroke:#336699,font-size:18px
	style BACKWARD fill:#ddeeff,stroke:#336699,font-size:18px
	style VERSION fill:#ddeeff,stroke:#336699,font-size:18px
	style BACKOFFICE fill:#ddeeff,stroke:#336699,font-size:18px
```
<p align="center"><u>Figure 1 — Installation process.</u></p>


### 1. Copy Extension

Copies the extension files from the repository checkout directory into the active version slot (flip/flop directory). This task only runs on the master node and is skipped entirely for local repositories, since the files are already available on disk.

### 2. Load Properties

Reads the `easy.properties` file from the extension and injects all key-value pairs into the SAP Commerce configuration system at runtime. A history of loaded properties is maintained so they can be cleanly reverted on uninstallation. If the file does not exist, this task is silently skipped.

### 3. Load Type Models

Adds the extension's generated Groovy model classes (from the `gensrc`-equivalent directory) to the Easy Groovy class loader. This makes type-safe generated model classes available to all subsequent Groovy scripts within the extension.

### 4. Load Easy Types

Reads the `easytypes.json` file from the extension resources and creates or updates Easy Type definitions in the type system. The type system cache is invalidated after this step to ensure the new types are immediately visible. If no `easy-types.json` is present, the task is skipped.

### 5. Load Beans

Executes `EasyBeans.groovy` to register Spring beans dynamically into the SAP Commerce application context. The binding exposes all existing Spring beans by name, so the script can reference and wire them directly. The Groovy class loader used for this step is shared across all installed extensions.

When an extension is installed again or updated, every node compiles its classes again. Another installed extension that uses these classes keeps the old ones until it is installed again or the node is restarted. If the new version of an extension calls something new in another one, install the other one first.

The old classes leave the memory with one of the next garbage collections, when no bean and no thread uses them any more. The model classes of the previous version stay until the next installation. If an extension keeps old classes itself, for example in a static field of another class, in a thread or in a `ThreadLocal`, stop or clear that in the method `destroy` of a bean that implements `DisposableBean`.

### 6. ImpEx Import

Imports ImpEx scripts from the extension's install impex directory. This task is restricted to the master node and local repositories to avoid duplicate data imports in a clustered environment. If the impex directory does not exist, the task completes without error.

### 7. Load Init Script

Executes the Groovy script configured as the extension's `init` entry point (typically `Init.groovy`). A `GroovyScriptEngine` is created for the extension's source path and cached by extension ID and resolved path for performance. If no init script is configured or the file does not exist, the task is skipped.

### 8. Synchronize with Blob Storage

Applies only when Azure Blob Media Storage is the active media strategy. On the master/integration node, the installed extension files are pushed to Blob Storage after installation. On all other cluster nodes, the files are pulled from Blob Storage so every node has a consistent view of the installed extensions.

### 9. Version Update

Records the installation outcome in the extension model: copies the available revision metadata to the installed revision, updates the last-installed revision, sets the active flip/flop phase, and persists the content hash. This task runs only on the master node and local repositories.

### 10. Update Backoffice Configuration

First installs the widgets, perspectives and beans that the extension has for the Backoffice, then merges its Backoffice configuration and loads its labels. The running Backoffice is not restarted. If a widget has an error, the task fails before anything of the Backoffice is changed. See [Easy Backoffice](building-blocks/easy-backoffice.md).

## Prerequisites

Before installation begins, the framework validates the following:

- **Repository checked out** — for Git-based repositories, the repository must have been checked out locally. If the repository directory does not exist, installation is blocked.
- **Easy version compatibility** — the extension's declared `easyVersion` must be compatible with the installed Easy Extension Framework version.
- **EASY dependency extensions installed** — all extensions declared as `EASY` dependencies (in the `requires` map) must already be installed. The error message identifies the missing dependency by `groupId:extensionId`.
- **Commerce extension dependencies deployed** — all SAP Commerce extensions declared as `COMMERCE` dependencies must be present in the current deployment.
- **Install configuration provided** — if the extension defines a `configurationSchema`, a valid configuration must be supplied before installation can proceed.

## Installing an Extension from HAC

To install all extensions of a repository at once, see [Actions for All Extensions of a Repository](actions-for-all-extensions-of-a-repository.md).

The management of extension deployments is done from the SAP Commerce Cloud Administration Console (HAC) under **Easy > Extensions**, which lists the extensions of all repositories. To send somebody a link to an extension, open it and copy the address of the page. Before installing an extension you must first update the repository to fetch the latest revision.

### List View

Click the **Install** button on the extension row. If the extension defines a configuration schema, clicking Install opens the install wizard where you can supply the required configuration before confirming. See [Easy Installation Wizard](building-blocks/easy-core/easy-installer/easy-installation-wizard.md#required-and-stored-values).

<figure markdown="1" style="text-align:center">

![Install button in list view](assets/images/install-button-list-view.png)

<figcaption><u>Figure 2 — Install button in list view.</u></figcaption>
</figure>

### Grid View

Click on the extension card to open the extension detail panel, then click the **Install** button inside the panel. If the extension requires configuration, the install wizard opens automatically.

<figure markdown="1" style="text-align:center">

![Install button in grid view](assets/images/install-button-grid-view.png)

<figcaption><u>Figure 3 — Install button in grid view.</u></figcaption>
</figure>
