# Reloading an Easy Extension

The term ***Reload*** refers to re-applying the runtime configuration of an already-installed easy extension without touching its deployed code or data. Use it when you need to pick up changes to properties, Spring beans, or init scripts without performing a full reinstallation.

## What Reload Does

Unlike a full installation, a reload does not copy extension files and does not execute ImpEx scripts. It reads the files of the *installed* version again, from `HYBRIS_DATA_DIR`, and applies the properties, the types, the Spring beans, the init script and the Backoffice configuration in them. It is faster than a full reinstall.

!!! note
    A reload never brings a new version. If the repository has a newer version of the extension, the reload still uses the installed one. To get the new version, update the repository and install the extension.

*Table 1 — Task comparison between a full installation and a reload.*

| Task | Install | Reload |
|---|:---:|:---:|
| Copy Extension | ✔ | — |
| Load Properties | ✔ | ✔ |
| Load Type Models | ✔ | ✔ |
| Load Easy Types | ✔ | ✔ |
| Load Beans | ✔ | ✔ |
| ImpEx Import | ✔ | — |
| Load Init Script | ✔ | ✔ |
| Synchronize with Blob Storage | ✔ | ✔ |
| Version Update | ✔ | — |
| Update Backoffice Configuration | ✔ | ✔ |
| Reload Dependent Extensions | ✔ | ✔ |

The diagram below illustrates the sequence of tasks executed during a reload. When Azure Blob Media Storage is the active media strategy, the framework first pulls the latest extension files from Blob Storage before proceeding with the runtime refresh steps.

```mermaid
flowchart LR
    START(( )) --> SYNC_GW{Blob\nStorage?}

    SYNC_GW -- Yes --> SYNC[Synchronize with\nBlob Storage]
    SYNC_GW -- No --> PROPS
    SYNC --> PROPS[Load\nProperties]

    PROPS --> TYPES[Load Type Models\nand Easy Types]
    TYPES --> BEANS[Load\nBeans]
    BEANS --> INIT[Load\nInit Script]
    INIT --> BACKOFFICE[Update Backoffice\nConfiguration]
    BACKOFFICE --> DEPENDENTS[Reload Dependent\nExtensions]
    DEPENDENTS --> END(( ))

    style START fill:#000,color:#000,stroke:#000
    style END fill:#000,color:#000,stroke:#000,stroke-width:4px
    style SYNC_GW fill:#fff,stroke:#000
    style SYNC fill:#ddeeff,stroke:#336699
    style PROPS fill:#ddeeff,stroke:#336699
    style TYPES fill:#ddeeff,stroke:#336699
    style BEANS fill:#ddeeff,stroke:#336699
    style INIT fill:#ddeeff,stroke:#336699
    style BACKOFFICE fill:#ddeeff,stroke:#336699
    style DEPENDENTS fill:#ddeeff,stroke:#336699
```
<p align="center"><u>Figure 1 — Reload process flow.</u></p>

## Reload of Dependent Extensions

An installation and a reload compile the classes of the extension again. Extensions that require it (`requires` in `easy.json`) still use the old classes and beans, so the framework reloads them too. This is the last task of an installation and of a reload.

- All installed extensions that require this one are reloaded, directly or through others, each after the extensions that it requires.
- Every node reloads them for itself.
- An extension can also replace a bean of the one that it requires, with `registerAlias`. The new bean is then in use until the other extension is loaded again, and after that its replacement. If the installation fails, the replacement stays.
- Each of them has its own event with its own log. If one can't be reloaded, the others are, and the installation ends with a warning that names it.

Between the new version and the reload of a dependent extension, its beans may not work for a moment. For an extension that handles orders or payments, choose a quiet time.

## Reload on Server Startup

All installed easy extensions are automatically reloaded every time the SAP Commerce Cloud server starts. Tomcat first starts all web applications, and after them the connectors that accept requests. The framework loads the extensions in between, so no request is answered before the loading has ended. For a load balancer, the node is still starting.

The server waits no longer than `easy.startup.load.timeout.seconds` (default `300`). After this time it accepts requests, and an error is written to the log. With `0` it does not wait, and the extensions are loaded up to 30 seconds after the server has started.

If an extension fails to load, or the synchronization from Blob Storage fails, the framework tries it again: `easy.startup.load.attempts` times in all (default `3`), with a longer pause after each attempt. If it still fails, the node runs without this extension, and the error is in the log. If the synchronization fails, it runs without any extension.

When Azure Blob Media Storage is configured, the framework synchronizes the installed extensions from Blob Storage as the first step of the reload, ensuring the runtime always reflects the latest persisted state.

### Extensions that are required for the startup

For some extensions, a node without them is worse than no node, for example if they replace a service for payments. Such an extension can say so in its `easy.json`:

```json
{
    "id": "refunds",
    "requiredForStartup": true
}
```

If the extension is still not loaded after the last attempt, or when the time limit is reached, the node stays out of service: Tomcat runs, but its ports are closed. The log names the extensions that are missing. HAC of this node can't be reached either, so use the log, or HAC of another node.

- The value is read from `easy.json` when the repository is updated, and is used for the installed extension from the next start of a node.
- If all nodes start at the same time and the extension fails on each of them, no node goes into service. To start them without the extension, for example to repair or uninstall it, set `easy.startup.required.enabled=false`.
- A node can only stay out of service if it waits for the extensions. With `easy.startup.load.timeout.seconds=0`, the value has no effect.
- After an update to a version of the framework that has this value, run a system update.

The table below summarises how a startup reload differs from a manual reload triggered from HAC.

*Table 2 — Startup reload vs. manual reload.*

| | Startup Reload | Manual Reload |
|---|---|---|
| **Trigger** | Automatic — fires when all web applications are started, before the server accepts requests | User-initiated from **Easy > Extensions** in HAC |
| **Scope** | All installed easy extensions, in dependency order | The selected extension, and the extensions that require it |
| **Timing** | Once per server start; skipped if already executed in this JVM lifetime | On demand at any time |
| **Cluster** | Each node reloads independently on its own startup | Targeted at the node that processes the HAC request |
| **Tasks executed** | The tasks in Figure 1. For Backoffice, the widgets and labels are loaded. The configuration is still stored, and is only added if a reset has taken it away. Dependent extensions need no extra reload | The tasks in Figure 1 |

## Reloading an Extension from HAC

To reload all extensions of a repository at once, see [Actions for All Extensions of a Repository](actions-for-all-extensions-of-a-repository.md).

You can manually trigger a reload at any time from the SAP Commerce Cloud Administration Console (HAC). Navigate to **Easy > Extensions** and locate the extension you want to reload.

If other installed extensions require it, HAC names them and asks before it reloads all of them. Otherwise the reload starts at once.

### List View

Click the **Reload** button directly on the extension row.

<figure markdown="1" style="text-align:center">

![Reload button in list view](assets/images/reload-button-list-view.png)

<figcaption><u>Figure 2 — Reload button in list view.</u></figcaption>
</figure>

### Grid View

Click on the extension card to open the extension detail panel, then click the **Reload** button inside the panel.

<figure markdown="1" style="text-align:center">

![Reload button in grid view](assets/images/reload-button-grid-view.png)

<figcaption><u>Figure 3 — Reload button in grid view.</u></figcaption>
</figure>

The HAC submits a reload extension event to the installer endpoint. To view the event logs after triggering a reload:

- **List view** — click the last action button on the extension row to view the logs.

<figure markdown="1" style="text-align:center">

![View event logs button in list view](assets/images/view-easy-event-logs-button-list-view.png)

<figcaption><u>Figure 4 — View event logs button in list view.</u></figcaption>
</figure>

- **Grid view** — click on the extension card to open the extension detail panel, then click the **View Event Logs** button.

<figure markdown="1" style="text-align:center">

![View event logs button in grid view](assets/images/view-easy-event-logs-button-grid-view.png)

<figcaption><u>Figure 5 — View event logs button in grid view.</u></figcaption>
</figure>
