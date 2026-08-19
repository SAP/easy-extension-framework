# Type of Easy Events

## Overview

Easy Events are categorized into two primary types based on the target of the action: **Repository Events** and **Extension Events**. Understanding these categories helps you manage Easy Repository updates and Easy Extension lifecycle operations effectively.

---

## Event Categories

The Easy Extension Framework organizes events into two distinct categories:

| Category | Purpose | Target | Supported Events |
|----------|---------|--------|------------------|
| **Repository Events** | Manage Easy Repository updates and synchronization | Easy Repository | Update Repository |
| **Extension Events** | Manage Easy Extension lifecycle operations | Easy Extension | Install, Reload, Uninstall |

---

## Repository Events

### Overview

Repository Events manage operations performed on an Easy Repository. These events are responsible for keeping your Easy Repository synchronized with its remote source.

### Supported Repository Events

The Easy Extension Framework supports one repository event type:

#### Update Repository

**Purpose**: Synchronizes the Easy Repository with its remote source

**Description**: 
The **Update Repository** event fetches the latest code and configurations from the remote location of the Easy Repository into the `HYBRIS_TEMP_DIR` directory of the SAP Commerce server installation.

**Key Details**:
- Source: Remote Easy Repository
- Destination: `HYBRIS_TEMP_DIR` directory
- Function: Fetch latest code and configurations
- Impact: Updates repository reference without affecting installed extensions

**Typical Use Cases**:
- Pulling latest Easy Extension versions from a remote repository
- Synchronizing configuration changes
- Updating extension definitions

**Documentation**: For detailed information on the processing and execution of this event, refer to the [Updating the Repository](../../../updating-the-repository.md) guide.

---

## Extension Events

### Overview

Extension Events manage the complete lifecycle of Easy Extensions—from initial installation through reloading configurations to final uninstallation. These events execute actions on Easy Extensions within the SAP Commerce Cloud Runtime.

### Supported Extension Events

The Easy Extension Framework supports three extension event types:

#### 1. Install Extension

**Purpose**: Deploy a new Easy Extension to the SAP Commerce Cloud Runtime

**Description**: 
The **Install Extension** event installs an Easy Extension from an Easy Repository into the SAP Commerce Cloud Runtime. This operation makes the extension available for use within the system.

**Key Details**:
- Source: Easy Repository
- Destination: SAP Commerce Cloud Runtime
- Storage: `HYBRIS_DATA_DIR`
- Function: Deploy and register extension
- Action: Full extension initialization with resources and configuration

**Workflow**:
1. Retrieves extension from Easy Repository
2. Registers extension in SAP Commerce Cloud Runtime
3. Initializes extension configuration and resources
4. Makes extension available for use

**Documentation**: For detailed information on the installation process and workflow, refer to the [Installing an Easy Extension](../../../installing-an-easy-extension.md) guide.

---

#### 2. Reload Extension

**Purpose**: Refresh an installed Easy Extension without reinstallation

**Description**: 
The **Reload Extension** event reloads an already installed Easy Extension in the SAP Commerce Cloud Runtime. The reloading process operates on the extension stored in the `HYBRIS_DATA_DIR` directory, where the extension was originally installed.

**Key Details**:
- Source: `HYBRIS_DATA_DIR`
- Scope: Already installed extensions only
- Function: Refresh extension configuration and code
- Action: Apply updates without full reinstallation
- State: Preserves existing extension state

**Workflow**:
1. Accesses extension from `HYBRIS_DATA_DIR`
2. Reloads extension configuration
3. Refreshes extension code and resources
4. Preserves existing extension state and data

**Documentation**: For detailed information on the reload process and workflow, refer to the [Reloading an Easy Extension](../../../reloading-an-easy-extension.md) guide.

---

#### 3. Uninstall Extension

**Purpose**: Remove an Easy Extension from the SAP Commerce Cloud Runtime

**Description**: 
The **Uninstall Extension** event uninstalls an already installed Easy Extension from the SAP Commerce Cloud Runtime. The uninstallation process operates on the extension stored in the `HYBRIS_DATA_DIR` directory, where the extension was originally installed.

**Key Details**:
- Source: `HYBRIS_DATA_DIR`
- Scope: Already installed extensions only
- Function: Remove extension from system
- Action: Full deactivation and cleanup
- Impact: Removes extension resources and configuration

**Workflow**:
1. Accesses extension from `HYBRIS_DATA_DIR`
2. Deactivates extension in SAP Commerce Cloud Runtime
3. Removes extension resources and configuration
4. Cleans up extension from the system

**Documentation**: For detailed information on the uninstallation process and workflow, refer to the [Uninstalling an Easy Extension](../../../uninstalling-an-easy-extension.md) guide.

---

## Event Comparison

### Repository vs Extension Events

| Aspect | Repository Events | Extension Events |
|--------|-------------------|------------------|
| **Count** | 1 event type | 3 event types |
| **Target** | Easy Repository | Easy Extension |
| **Primary Function** | Synchronization | Lifecycle Management |
| **Typical Frequency** | As needed | Multiple per deployment |

### Extension Events Lifecycle Comparison

| Event | Stage | Source | Destination | Requirement |
|-------|-------|--------|-------------|-------------|
| **Install** | Deployment | Repository | Runtime | Extension not installed |
| **Reload** | Update | `HYBRIS_DATA_DIR` | Runtime | Extension already installed |
| **Uninstall** | Removal | `HYBRIS_DATA_DIR` | - | Extension already installed |

---

## Common Workflows

| Workflow | Goal | Step 1 | Step 2 |
|----------|------|--------|--------|
| **Initial Setup** | Deploy new extension | Update Repository | Install Extension |
| **Reload Installed** | Reload installed extension | Reload Extension | - |
| **Upgrade Extension** | Switch to new version | Update Repository | Install Extension |
| **Clean Removal** | Remove extension completely | Uninstall Extension | — |

---

## Summary

- **Repository Events**: Keep your Easy Repository synchronized with remote sources
- **Extension Events**: Manage the complete lifecycle of Easy Extensions in SAP Commerce Cloud
- **Coordination**: Repository updates typically precede extension installation/reload operations
- **Storage**: Repository uses `HYBRIS_TEMP_DIR`; Extensions use `HYBRIS_DATA_DIR`
