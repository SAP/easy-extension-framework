# Uninstallation Tasks

The uninstallation of an Easy Extension performs the following tasks:

1. Synchronize with Blob Storage
2. Uninstall Backoffice Configuration
3. ImpEx Import (from `src/main/resources/impex/uninstall`)
4. Easy Type (removes the dynamic attributes)
5. Unload Properties
6. Version Update

The overall applicability and processing of uninstallation tasks across all scenarios:

```mermaid
flowchart LR
    subgraph MN["Master Node"]
        direction LR
        M1[Sync with\nBlob Storage] --> M2[Uninstall Backoffice\nConfigurations] --> M3[ImpEx Import] --> M4[Easy Type] --> M5[Unload Properties] --> M6[Version Update]
    end
    subgraph BN["Backoffice Nodes"]
        direction LR
        B1[Sync with\nBlob Storage] --> B2[Uninstall Backoffice\nConfigurations] --> B3[Easy Type] --> B4[Unload Properties]
    end
    subgraph ON["Other Nodes"]
        direction LR
        O1[Sync with\nBlob Storage] --> O2[Easy Type] --> O3[Unload Properties]
    end
```

*Figure | Uninstall Extension Tasks*
