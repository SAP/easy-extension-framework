# Easy Logger

Easy Extension Framework exposes a pre-configured logger for each Easy Extension so that log output can be identified per extension without any additional setup.

## Logger Variable

Inside any Groovy script within an Easy Extension (including `EasyBeans.groovy` and `Init.groovy`), a `logger` variable is automatically bound to an SLF4J logger named `easy.<extensionId>`:

```groovy
logger.info  "[${extension.id}] - Starting installation..."
logger.debug "[${extension.id}] - Debug detail: ${someValue}"
logger.warn  "[${extension.id}] - Something unexpected: ${message}"
logger.error "[${extension.id}] - Error during processing", exception
```

The logger name follows the pattern `easy.<extensionId>`, for example `easy.demo` for an extension with id `demo`.

## Activating Debug Logging

To enable `DEBUG`-level output for a specific extension, add the following property to `local.properties`:

```properties
log4j2.logger.easy.demo.name = easy.demo
log4j2.logger.easy.demo.level = DEBUG
```

Replace `demo` with the `id` of your Easy Extension.

To enable debug logging for **all** Easy Extensions at once:

```properties
log4j2.logger.easy.level = DEBUG
```

!!! note
    Log level changes in `local.properties` take effect after a server restart. For runtime changes, use the SAP Commerce Administration Console log level editor under **Platform > Logging**.
