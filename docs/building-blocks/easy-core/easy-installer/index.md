# Easy Installer

The Easy Extension Framework uses the Easy Installer to execute a sequential set of tasks for each Easy Event.

## Processing of Easy Events for Easy Repository

The Easy Installer processes each repository event as shown below:

```mermaid
flowchart TD
    S(["●"]) --> CE[Create Event]
    CE --> A{Async?}

    A -->|No| UMI[Update Master Node Info]
    UMI --> CREP[Create Local Repository Event]
    CREP --> CLE[Create Local Event]

    A -->|Yes| CEn{Cluster\nEnabled?}
    CEn -->|Yes| CME["Create Installer Event\nfor Master Node\n→ Publish"]
    CEn -->|No| CLE

    CME --> MN

    subgraph MN["At Master Node"]
        direction TB
        CLE2[Create Local Event] --> VE2{Valid Event?}
        VE2 -->|No| LogE2[Log Error]
        VE2 -->|Yes| GLR2[Get Latest From Repository]
        GLR2 --> Parse2[Parse Easy Extensions]
        Parse2 --> Upd2[Update Persistence Layer]
    end

    CLE --> VE{Valid Event?}
    VE -->|No| LogE[Log Error]
    LogE --> Done(["◎"])
    VE -->|Yes| GLR[Get Latest From Repository]
    GLR --> Parse[Parse Easy Extensions]
    Parse --> Update[Update Persistence Layer]
    Update --> Clust{Cluster\nEnabled?}
    Clust -->|No| Done
    Clust -->|Yes| RestEvt["Create Repository Events\nfor Remaining Nodes → Publish"]

    RestEvt --> RN

    subgraph RN["At Rest of All Nodes"]
        direction TB
        CLE3[Create Local Event] --> GLR3[Get Latest From Repository]
    end

    RN --> Done
    MN --> Done
```

*Figure | Processing of an Easy Event for the Repository in Easy Installer*

## Processing of Easy Events for Easy Extensions

The Easy Installer processes each extension event as shown below:

```mermaid
flowchart TD
    S(["●"]) --> CE[Create Event]
    CE --> A{Async?}

    A -->|No| UMI[Update Master Node Info]
    UMI --> CLEP[Create Local Extension Event]
    CLEP --> CLE[Create Local Event]

    A -->|Yes| CEn{Cluster\nEnabled?}
    CEn -->|Yes| CME["Create Installer Event\nfor Master Node\n→ Publish"]
    CEn -->|No| CLE

    CME --> MN

    subgraph MN["At Master Node"]
        direction TB
        CLE2[Create Local Event] --> VE2{Valid Event?}
        VE2 -->|No| LogE2[Log Error]
        VE2 -->|Yes| CST2[Configure & Schedule Tasks]
        CST2 --> PT2[Process Tasks]
    end

    CLE --> VE{Valid Event?}
    VE -->|No| LogE[Log Error]
    LogE --> Done(["◎"])
    VE -->|Yes| CST[Configure & Schedule Tasks]
    CST --> PT[Process Tasks]
    PT --> Clust{Cluster\nEnabled?}
    Clust -->|No| Done
    Clust -->|Yes| RestEvt["Create Extension Events\nfor Remaining Nodes → Publish"]

    RestEvt --> RN

    subgraph RN["At Rest of All Nodes"]
        direction TB
        CLE3[Create Local Event] --> CST3[Configure & Schedule Tasks]
        CST3 --> PT3[Process Tasks]
    end

    RN --> Done
    MN --> Done
```

*Figure | Processing of an Easy Event for Extension in Easy Installer*

## Users of the Easy tab

Two groups open the `Easy` tab of the SAP Commerce Administration Console for users who are not in `admingroup`:

| Group | May |
|---|---|
| `hac_console_easy_viewer` | See the repositories, the extensions and the events, but not the login of a repository and the configuration of an extension |
| `hac_console_easy_admin` | Also update repositories, and install, reload and uninstall extensions, one or [all of a repository](../../../actions-for-all-extensions-of-a-repository.md). Secret settings of an extension are only named, not shown |

Both groups come with the essential data of `easycore`, so an existing system needs a system update to get them. They are members of `hac_monitoring_memory_limited`, because the console lets only members of its own groups sign in. All other users get the status `403` and a page that names the groups.

!!! warning
    An easy extension runs its own code in SAP Commerce. Give `hac_console_easy_admin` only to users who may also run scripts in the console.
