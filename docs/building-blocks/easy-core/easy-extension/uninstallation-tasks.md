# Uninstallation Tasks

The uninstallation of an Easy Extension performs the following tasks:

1. Unload Properties
2. ImpEx Import (from `src/main/resources/impex/uninstall`)
3. Uninstall Backoffice Configuration
4. Version Update
5. Synchronize with Blob Storage

The overall applicability and processing of uninstallation tasks across all scenarios:

```mermaid
flowchart LR
    subgraph MN["Master Node"]
        direction LR
        M1[Sync with\nBlob Storage] --> M2[Uninstall Backoffice\nConfigurations] --> M3[ImpEx Import] --> M4[Unload Properties] --> M5[Version Update]
    end
    subgraph BN["Backoffice Nodes"]
        direction LR
        B1[Sync with\nBlob Storage] --> B2[Uninstall Backoffice\nConfigurations] --> B3[Unload Properties]
    end
    subgraph ON["Other Nodes"]
        direction LR
        O1[Sync with\nBlob Storage] --> O2[Unload Properties]
    end
```

*Figure | Uninstall Extension Tasks*
