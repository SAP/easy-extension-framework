# Easy Events

An Easy Event contains the configurations of an action from the user to perform on an Easy Extension or on the Easy repository. 

## Type of Easy Events
There are following type of events supported currently in the Easy Extension Framework:

- Update the latest from remote for an Easy Repository
- Install an Easy Extension
- Reload an Easy Extension
- Uninstall an Easy Extension

## Global and Local Events

A global Easy Event is a wrapper containing the configurations of the action from the user. However, the Local Easy Event contains the tasks to perform on a particular server where the application is running.

Processing of each Easy Event produces a Local Event for each of the server nodes belonging to the cluster for local processing on the server nodes. As the non-clustered setup does not contain more than one server node, in this situation there will always be only one local event for each global event. The figure below depicts the local events distribution per global event.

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

*Figure | Global and Local Easy Events*

## Processing of Easy Events
The processing of an Easy Event varies depending on the environment setup and whether it is processed synchronously or asynchronously.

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
    ClustS -->|Yes| POR[Process on Remaining Nodes]
    POR --> End

    PA --> ClustA{Cluster Enabled?}
    ClustA -->|Yes| SCP[Schedule for Cluster Processing]
    SCP --> End
    ClustA -->|No| PEL[Publish Event for Local Processing]
    PEL --> End
```

*Figure | Processing of Easy Events*
