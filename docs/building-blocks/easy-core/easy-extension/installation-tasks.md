# Installation Tasks

The installation of an Easy Extension performs the following Tasks:

1. Copy Extension
2. Load Properties
3. Load Type Models
4. Load Easy Types
5. Load Beans
6. ImpEx Import
7. Load Init Script
8. Synchronize with Blob Storage
9. Version Update
10. Update Backoffice Configuration

The overall applicability and processing of tasks for installation of an Easy Extension varies for different environment and node setups as shown below:

```mermaid
flowchart LR
    subgraph MN["Master Node"]
        direction LR
        M1[Copy Extension] --> M2[Load Properties] --> M3[Load Type Models] --> M4[Load Easy Types] --> M5[Load Beans] --> M6[ImpEx Import] --> M7[Load Init Script] --> M8[Sync with\nBlob Storage] --> M9[Version Update]
    end
    subgraph BN["Backoffice Nodes"]
        direction LR
        B1[Sync with\nBlob Storage] --> B2[Load Properties] --> B3[Load Type Models] --> B4[Load Easy Types] --> B5[Load Beans] --> B6[Load Init Script] --> B7[Update Backoffice\nConfigurations]
    end
    subgraph ON["Other Nodes"]
        direction LR
        O1[Sync with\nBlob Storage] --> O2[Load Properties] --> O3[Load Type Models] --> O4[Load Easy Types] --> O5[Load Beans] --> O6[Load Init Script]
    end
```

*Figure | Install Extension Tasks*