# Validation of Easy Event

The easy events are validated before processing and there is a chain of validation based on what type of event it is. If the validation for the easy event passes then the event can be processed otherwise the validation failure of the event is captured and the event cannot be processed.

The figure below represents the validation chains for the Repository and Extension events.

**Repository Event validation chain**

```mermaid
flowchart LR
    S(["●"]) --> EE1{Easy\nEnabled?}
    EE1 -->|No| LET["Log Error &\nTerminate Event"]
    EE1 -->|Yes| RH{Repository\nHash Valid?}
    RH -->|No| LET
    RH -->|Yes| PE1[Process Event]
    PE1 --> End1(["◎"])
    LET --> End1
```

**Extension Event validation chain**

```mermaid
flowchart LR
    S(["●"]) --> EE{Easy\nEnabled?}
    EE -->|No| LET["Log Error &\nTerminate Event"]
    EE -->|Yes| RH{Repository\nHash Valid?}
    RH -->|No| LET
    RH -->|Yes| RC{Repository\nChecked Out?}
    RC -->|No| LET
    RC -->|Yes| EP{Prerequisites\nMet?}
    EP -->|No| LET
    EP -->|Yes| EH{Extension\nHash Valid?}
    EH -->|No| LET
    EH -->|Yes| MN{Installation on\nMaster Node?}
    MN -->|No| PE[Process Event]
    MN -->|Yes| EC{Extension\nFiles Valid?}
    EC -->|No| LET
    EC -->|Yes| PE
    PE --> End(["◎"])
    LET --> End
```

*Figure | Easy Event Validation Chain*

## Validators in Repository Event Validation Chain
The repository validation chain is applicable to repository events. Refer to the [Repository Events](type-of-easy-events.md#repository-events) documentation to know the supported repository events.

The validators in the repository validation chain does the following type of validations:

### Validate if Easy is Enabled
This validation checks if the Easy Extension Framework is enabled in the running system. This check is done by evaluating the property `easy.enabled` if the value of the property is `true` then the validation heck passes otherwise fails. The validator class `AbstractEasyEventValidator` represents this validation.

### Validate if Repository Hash is valid
This validation evaluates the security of Easy Repository configurations against the configured checksum hash for the Easy repository. If the checksum hash matches then the validation passes otherwise this validation fails. The validator class `EasyRepositoryHashValidator` represents this validation. For information on how to secure and Easy Repository refer to the [Securing the repository configurations](../easy-repository/securing-the-repository-configurations.md) documentation.

> This validation is ignored is the Easy Repository is a Local Repository. Refer to the [Supported Repository Types](../easy-repository/index.md#supported-repository-types) to know all supported types of Easy Repositories.

## Validators in Extension Event Validation Chain
The extension validation chain is applicable to extension events. Refer to the [Extension Events](type-of-easy-events.md#extension-events) documentation to know the supported extension events.

The validators in the extension validation chain includes all the validations from the repository validation chain. In addition, following additional type of validations are performed:

### Validate if the Easy Repository is checked out
The checkout of the Easy Repository happens in the `HYBRIS_TEMP_DIR`. The temp directory is cleaned up on execution of the `clean` target of SAP Commerce build framework. Similarly, at SAP Commerce Cloud, with a new deployment, restart of the service or with scale-up events, new pods may be provisioned. With the provisioning of the new pods the existing checked out repository code may not exist. In such scenarios, the extension events specially the `INSTALL_EXTENSION` event may fail while copying the easy extension to the data directory. For more information on the installer process refer to the [Easy Installer](../easy-installer/index.md) documentation.

To ensure a preventive validation for the installation, this validator checks if the repository is checked out in the `HYBRIS_TEMP_DIR`. The validator class `EasyRepositoryCheckoutStatusValidator` represents this validation.

### Validate if the event meets the Extension Event Prerequisites
There are prerequisites for each of the extension event. So, it becomes necessary to ensure that the prerequisites are met. The validator class `EasyExtensionPrerequisitesValidator` represents this validation.

### Validate if Extension Hash is valid
This validation evaluates the security of Easy Extension files at the file system if these are maliciously modified during the reloading or uninstallation of Easy Extension. If the checksum hash calculated at run time matches with the precalculated hash at installation of Easy Extension then the validation passes otherwise this validation fails. The validator class `EasyExtensionHashValidator` represents this validation.

### Validate if the Extension Files are valid
This validation is only done for the `INSTALL_EXTENSION` event, which is also used for an update, and only on the master node. It checks the files of the new version in the checked out repository, before anything is copied or loaded. If it fails, the other nodes do not get the event. The validator class `EasyExtensionContentEventValidator` represents this validation. It checks:

- **Easy types**: `easytypes.json` must be readable, and the [type codes](../../easy-type/index.md#type-codes) must be allowed

A Commerce extension can add its own checks. Implement `EasyExtensionContentValidator` and add the bean to the list `easyExtensionContentValidators` with a `listMergeDirective`. Throw a `ValidationException` if the extension can't be installed.
