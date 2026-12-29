# Easy Logger

## Overview

The Easy Extension Framework provides a pre-configured logger for each Easy Extension, enabling you to track extension-specific log output without additional setup. Each extension automatically gets a dedicated SLF4J logger that makes it easy to identify and filter logs by extension.

**Key Features:**
- Automatic logger setup per extension
- Extension-specific log identification
- Flexible log level configuration
- Integration with SAP Commerce logging infrastructure

---

## Logger Setup

### Automatic Logger Binding

Inside `EasyBeans.groovy`, a `logger` variable is automatically bound and ready to use. No initialization or configuration is required.

The following table shows which variables are automatically bound in each script type:

| Script | `logger` | `extension` | `spring` |
|--------|----------|-------------|---------|
| `EasyBeans.groovy` | ✓ | ✓ | — |
| `Init.groovy` | — | — | ✓ |

In `Init.groovy`, use `LoggerFactory.getLogger()` to obtain a logger explicitly:

```groovy
// Init.groovy
import org.slf4j.LoggerFactory
def log = LoggerFactory.getLogger('easy.myextension')
log.info "Init.groovy executing"
```

### Logger Naming Convention

Each extension's logger follows a consistent naming pattern:

```
easy.<extensionId>
```

**Example**: An extension with ID `demo` will use logger name `easy.demo`

### Basic Usage

The logger supports standard SLF4J logging levels:

```groovy
logger.info  "[${extension.id}] - Starting installation..."
logger.debug "[${extension.id}] - Debug detail: ${someValue}"
logger.warn  "[${extension.id}] - Something unexpected: ${message}"
logger.error "[${extension.id}] - Error during processing", exception
```

### Logging Levels

| Level | Severity | Use Case | Example |
|-------|----------|----------|---------|
| **ERROR** | Critical | Errors that require immediate attention | Failed operations, exceptions |
| **WARN** | Warning | Potential issues or unexpected conditions | Deprecated usage, missing optional configuration |
| **INFO** | Information | Significant events and state changes | Extension started, operation completed |
| **DEBUG** | Detailed | Detailed information for troubleshooting | Variable values, processing steps |
| **TRACE** | Very Detailed | Most detailed tracing information | Entry/exit points, detailed flow |

---

## Configuring Log Levels

### Per-Extension Configuration

To enable `DEBUG`-level output for a specific extension, add the following property to `local.properties`:

```properties
log4j2.logger.easy.demo.name = easy.demo
log4j2.logger.easy.demo.level = DEBUG
```

Replace `demo` with the ID of your Easy Extension.

**Example Configurations:**

| Extension ID | Configuration |
|---|---|
| `myextension` | `log4j2.logger.easy.myextension.name = easy.myextension`<br/>`log4j2.logger.easy.myextension.level = DEBUG` |
| `advanced-service` | `log4j2.logger.easy.advanced-service.name = easy.advanced-service`<br/>`log4j2.logger.easy.advanced-service.level = DEBUG` |

### Global Configuration for All Extensions

To enable DEBUG logging for **all** Easy Extensions at once:

```properties
log4j2.logger.easy.name = easy
log4j2.logger.easy.level = DEBUG
```

This sets the log level for the `easy` logger and all child loggers (`easy.*`).

### Log Level Precedence

If both global and per-extension configurations are present, the per-extension configuration takes precedence:

```properties
# Global setting for all easy extensions
log4j2.logger.easy.name = easy
log4j2.logger.easy.level = WARN

# Specific setting for demo extension (overrides global)
log4j2.logger.easy.demo.name = easy.demo
log4j2.logger.easy.demo.level = DEBUG
```

In this example, `easy.demo` logs at DEBUG level while all other extensions log at WARN level.

---

## Applying Configuration Changes

### Configuration File Method

Log level changes in `local.properties` take effect after a server restart.

### Runtime Changes

For immediate log level changes without restart:
1. Navigate to **SAP Commerce Administration Console**
2. Go to **Platform > Logging**
3. Find the logger named `easy.<extensionId>`
4. Update the log level
5. Changes take effect immediately

---

## Best Practices

### Extension Identification
Always include the extension ID in your log messages for clarity:
```groovy
logger.info "[${extension.id}] - Processing started"
```

### Logging Levels
- Use **ERROR** for failures that stop processing
- Use **WARN** for issues that don't stop processing but need attention
- Use **INFO** for important state changes and lifecycle events
- Use **DEBUG** for troubleshooting information (verbose)

### Structured Logging
Include relevant context in your log messages:
```groovy
logger.debug "[${extension.id}] - Installing from: ${repository.url}"
```

### Avoid Over-Logging
Debug logging at the INFO or WARN level to reduce performance impact in production.

---

## Troubleshooting

### Logs Not Appearing

**Issue**: Configured logging is not showing up

**Possible Causes and Solutions**:

| Cause | Solution |
|-------|----------|
| Wrong logger name | Verify logger name is `easy.<extensionId>` (case-sensitive) |
| Configuration not saved | Save `local.properties` and restart the server |
| Log level too high | Check that your log level is set to INFO or DEBUG, not ERROR/WARN only |
| Extension not initialized | Ensure the extension is installed and active |

### Finding Extension Logs

Extension logs are written to the SAP Commerce Cloud log files:
- **Location**: `<HYBRIS_HOME>/log/`
- **Filename**: `tomcat.log` (default) or configured log file
- **Filter by Extension**: Search for `easy.<extensionId>` in log files

### Resetting Log Configuration

To reset logging to default levels:
1. Remove or comment out custom logger configurations in `local.properties`
2. Restart the server
3. Alternatively, use the Administration Console to reset logger settings

---

## Examples

### Example 1: Extension Installation Logging

```groovy
// EasyBeans.groovy
logger.info "[${extension.id}] - Extension initialization started"
logger.debug "[${extension.id}] - Loading configuration from: ${configFile}"

try {
    logger.info "[${extension.id}] - Configuration loaded successfully"
} catch (Exception e) {
    logger.error "[${extension.id}] - Configuration loading failed", e
}
```

### Example 2: Enabling Debug for Troubleshooting

Add following environment properties:
```properties
log4j2.logger.easy.myextension.name = easy.myextension
log4j2.logger.easy.myextension.level = DEBUG
```

Then in your extension code:
```groovy
logger.debug "[${extension.id}] - Extension variable: ${extensionVar}"
logger.debug "[${extension.id}] - Processing step completed"
```
