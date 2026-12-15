# Reload Tasks

The reload of an Easy Extension performs the following Tasks:

1. Load Properties
2. Load Type Models
3. Load Easy Types
4. Load Beans
5. Load Init Script

The overall applicability and processing of tasks for reloading of an Easy Extension in all scenarios:

```mermaid
flowchart LR
    subgraph AN["All Nodes"]
        direction LR
        R1[Load Properties] --> R2[Load Type Models] --> R3[Load Easy Types] --> R4[Load Beans] --> R5[Load Init Script]
    end
```

*Figure | Reload Extension Tasks*