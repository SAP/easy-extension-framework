# Uninstalling an Easy Extension

The term ***Uninstall*** refers to removing an easy extension from the active SAP Commerce Cloud runtime. Uninstallation removes the extension's runtime properties, reverses its uninstall data, updates its installation status, and removes its Backoffice configuration contributions.

## Uninstallation Task Chain

An uninstallation executes the following tasks in sequence. Tasks that change persistent state or import data run on the master node; runtime and Backoffice cleanup runs on every applicable node.

*Table 1 — Uninstallation tasks and their applicability.*

| # | Task | Master Node | Other Nodes | Local Repository |
|---|---|:---:|:---:|:---:|
| 1 | Synchronize with Blob Storage | ✔ | ✔ | — |
| 2 | Uninstall Backoffice Configuration | ✔ | ✔ | ✔ |
| 3 | ImpEx Import | ✔ | — | ✔ |
| 4 | Easy Type | ✔ | ✔ | ✔ |
| 5 | Unload Properties | ✔ | ✔ | ✔ |
| 6 | Version Update | ✔ | — | ✔ |

```mermaid
%%{init: {'themeVariables': {'fontSize': '18px'}, 'flowchart': {'nodeSpacing': 55, 'rankSpacing': 75}}}%%
flowchart TD
	START(( )) --> SYNC_GW{Blob Storage<br/>enabled?}
	SYNC_GW -- Yes --> SYNC[Synchronize from<br/>Blob Storage<br/>All non-local nodes]
	SYNC_GW -- No --> BACKOFFICE[Uninstall Backoffice<br/>Configuration<br/>All nodes]
	SYNC --> BACKOFFICE
	BACKOFFICE --> IMPEX[ImpEx Import<br/>Master + Local only]
	IMPEX --> TYPES[Easy Type<br/>All nodes]
	TYPES --> PROPS[Unload Properties<br/>All nodes]
	PROPS --> VERSION[Version Update<br/>Master + Local only]
	VERSION --> END(( ))

	style START fill:#000,color:#000,stroke:#000
	style END fill:#000,color:#000,stroke:#000,stroke-width:4px
	style SYNC_GW fill:#fff,stroke:#000,font-size:18px
	style SYNC fill:#ddeeff,stroke:#336699,font-size:18px
	style IMPEX fill:#ddeeff,stroke:#336699,font-size:18px
	style TYPES fill:#ddeeff,stroke:#336699,font-size:18px
	style PROPS fill:#ddeeff,stroke:#336699,font-size:18px
	style VERSION fill:#ddeeff,stroke:#336699,font-size:18px
	style BACKOFFICE fill:#ddeeff,stroke:#336699,font-size:18px
```
<p align="center"><u>Figure 1 — Uninstallation process.</u></p>

### 1. Synchronize with Blob Storage

When Azure Blob Media Storage is active, the framework synchronizes the installed extension directory from Blob Storage on non-local nodes before removing the extension. Uninstallation never pushes files to Blob Storage; the synchronization processor uses the backward, Blob-to-node direction for uninstall events. Local repositories skip this task.

When Blob Storage is not configured, the task is skipped and the chain continues with the uninstall ImpEx import.

### 2. Uninstall Backoffice Configuration

Removes the widgets, perspectives, beans and labels of the extension from the Backoffice, resets the Backoffice configuration, and rebuilds it from the installed files of the remaining easy extensions. The Backoffice is not restarted. Users see the change when they load the page again. The task runs before the uninstall ImpEx task on all applicable nodes.

### 3. ImpEx Import

Imports the scripts from the extension's uninstall ImpEx directory. The scripts can reverse the data setup performed during installation. This task runs only on the master node and local repositories to prevent duplicate data changes in a clustered environment. If the uninstall directory does not exist, the task completes without error.

### 4. Easy Type

Removes the dynamic attributes that the extension has added to a type. Their attribute handlers are beans of the extension. Without the handler, SAP Commerce can neither create nor load an item of the type, for example a cart. It also removes the one-to-many relations of the extension. Their columns keep the values, so the items are linked again after the next installation. Types, persistent attributes and many-to-many relations stay, because they can have data.

### 5. Unload Properties

Reads the extension's `easy.properties` file and restores each property from the framework's properties history. The value from before the first installation is back, also after updates of the extension. A property that did not exist before is removed, and a property that somebody else changed after the installation keeps its value. If the file does not exist, the task is skipped.

### 6. Version Update

Marks the extension as no longer installed by setting its installed status to `false` and saving the extension model. This task runs only on the master node and local repositories.

## Prerequisites

Before uninstallation begins, the framework verifies that no other installed easy extension depends on the selected extension. Dependent extensions must be uninstalled first. HAC and the Admin API refuse the action at once and name these extensions; no event starts. The extension's installation configuration is retained by the framework and is not requested again during uninstallation.

## Uninstalling an Extension from HAC

To uninstall all extensions of a repository at once, see [Actions for All Extensions of a Repository](actions-for-all-extensions-of-a-repository.md).

The management of extension deployments is done from the SAP Commerce Cloud Administration Console (HAC) under **Easy > Extensions**. Locate an installed extension and use its **Uninstall** action.

HAC first asks the server what would happen, and shows it in a dialog:

- If other installed extensions require the extension, the dialog names them with their versions. You can only close it. Uninstall them first.
- Otherwise it says what is removed and what is kept, on how many nodes, and which uninstall scripts run. If the node that you use does not have the files of the extension, it can't name the scripts and says so.

Nothing starts before you click the button with the name of the extension. If the server refuses the action, the dialog stays open with the reason.

The button is only there for users who may change something. See [Users of the Easy tab](building-blocks/easy-core/easy-installer/index.md#users-of-the-easy-tab).

### List View

Click the **Uninstall** button on the installed extension's row. Review the confirmation dialog before proceeding, because the uninstall ImpEx scripts may change persistent data.

<figure markdown="1" style="text-align:center">

![Uninstall button in list view](assets/images/uninstall-button-list-view.png)

<figcaption><u>Figure 2 — Uninstall button in list view.</u></figcaption>
</figure>

### Grid View

Click the installed extension card to open its detail panel, then click the **Uninstall** button inside the panel. Confirm the operation in the dialog to start the uninstallation task chain.

<figure markdown="1" style="text-align:center">

![Uninstall button in grid view](assets/images/uninstall-button-grid-view.png)

<figcaption><u>Figure 3 — Uninstall button in grid view.</u></figcaption>
</figure>
