# Easy Events

## Overview

An Easy Event encapsulates the configuration of user actions performed on Easy Extensions or Easy repositories. Events are the mechanism through which the Easy Extension Framework manages extension lifecycle operations across single and clustered environments.

Key concepts:
- **Global Events**: User-initiated action requests
- **Local Events**: Server-specific task execution
- **Asynchronous Processing**: Support for concurrent cluster operations

---

## Event Types

The Easy Extension Framework currently supports four types of events:

| Event Type | Purpose | Description |
|---|---|---|
| **Repository Update** | Update from remote | Retrieve and synchronize the latest Easy Extension configurations from a remote repository |
| **Install Extension** | Install | Deploy and activate a new Easy Extension in the SAP Commerce Cloud instance |
| **Reload Extension** | Reload | Refresh an existing Easy Extension's configuration without full reinstallation |
| **Uninstall Extension** | Uninstall | Remove and deactivate an Easy Extension from the SAP Commerce Cloud instance |

---

## Global and Local Events

### Event Architecture

Easy Events follow a two-tier architecture:

- **Global Easy Event**: A wrapper containing user-provided action configurations. This represents the initial request from a user or system action.
- **Local Easy Event**: Contains the specific tasks to be executed on a particular server node. Each server in a cluster receives its own local event derived from the global event.

### Event Distribution

Processing a single global Easy Event results in the creation of one local event per server node in the cluster:

**Non-Clustered Setup:**
- One global event creates one local event for processing on the single server node

**Clustered Setup:**
- One global event creates multiple local events—one for each server node (Background Processing, Backoffice, API, Accelerators Storefront, etc.)

The diagram below illustrates this distribution pattern:

```mermaid
flowchart TD
    subgraph NC["Non-Clustered Setup"]
        direction TB
        E1["Easy Event"]
        L1["Easy Local Event\n― Local ―"]
        E1 --> L1
    end

    subgraph C["Clustered Setup"]
        direction TB
        E2["Easy Event"]
        L2["Easy Local Event\n― Background Processing ―"]
        L3["Easy Local Event\n― Backoffice ―"]
        L4["Easy Local Event\n― API ―"]
        L5["Easy Local Event\n― Acc Storefront ―"]
        E2 --> L2
        E2 --> L3
        E2 --> L4
        E2 --> L5
    end
```

---

## Event Processing

### Overview

The processing flow of an Easy Event varies based on the deployment environment (clustered or non-clustered) and whether it is configured for synchronous or asynchronous execution.

### Processing Flow

The following diagram illustrates the complete event processing lifecycle:

```mermaid
flowchart TD
    S(["●"]) --> CE[Create Event]
    CE --> Async{Async?}

    Async -->|No| PS[Process Synchronously]
    Async -->|Yes| PA[Process Asynchronously]

    PS --> UMI[Update Master Node Info]
    UMI --> CLE[Create Local Event]
    CLE --> Err{Error?}
    Err -->|Yes| LogE[Log Error for Event]
    LogE --> End(["◎"])
    Err -->|No| POC[Process on Current Node]
    POC --> ClustS{Cluster Enabled?}
    ClustS -->|No| End
    ClustS -->|Yes| FailS{Installation failed?}
    FailS -->|Yes| End
    FailS -->|No| POR[Process on Remaining Nodes]
    POR --> End

    PA --> ClustA{Cluster Enabled?}
    ClustA -->|Yes| SCP[Schedule for Cluster Processing]
    SCP --> End
    ClustA -->|No| PEL[Publish Event for Local Processing]
    PEL --> End
```

### Processing Modes

| Mode | Behavior | Use Case |
|------|----------|----------|
| **Synchronous** | Event processes immediately, blocks until completion | Single node or immediate results required |
| **Asynchronous** | Event processing scheduled for background execution | Clustered setup or non-blocking operation needed |

In a cluster, a synchronous **installation** is only possible on a node of the master node group (`easy.master.nodegroup`). On another node, `easyInstaller.install` with `async` = `false` starts the installation asynchronously on the master node, with a warning in the log. It returns the event code before the installation has ended. The reason is that only the master node copies the files of the extension, and a synchronous call is processed first on the node where it was made. Initializations and the reload after a start are not affected.

An event is never processed in one database transaction, neither as an event of the platform (`easy.installer.legacy.mode=true`, the default) nor as a task of the task engine (`false`). So an ImpEx script of an extension can start work in other threads and wait for it, for example a catalog synchronization. It also means that nothing is rolled back if a step fails: what was imported before stays.

### Processing Steps

1. **Event Creation** - Global Easy Event is created from user action
2. **Mode Selection** - Determines if processing is synchronous or asynchronous
3. **Node Management** - Updates master node information
4. **Local Event Creation** - Creates local events for each server node
5. **Node Processing** - Executes on current node, then remaining cluster nodes (if clustered)
6. **Error Handling** - Captures and logs any errors during processing

---

## Best Practices

- **Asynchronous for Clusters**: Use asynchronous processing in clustered environments to avoid blocking operations
- **Error Monitoring**: Monitor event processing logs to ensure successful execution across all cluster nodes
- **Dependency Order**: Consider event dependencies when processing multiple events in sequence
