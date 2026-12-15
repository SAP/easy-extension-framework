package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@IntegrationTest
@DisplayName("EasyExtensionCopyTaskConfigurer Integration Tests")
class EasyExtensionCopyTaskConfigurerIntegrationTest extends AbstractTaskConfigurerIntegrationTest {

    @Resource
    private EasyExtensionTaskConfigurer easyCopyExtensionTaskConfigurer;

    @Resource
    private ConfigurationService configurationService;

    static Stream<Arguments> exceptionScenarios() {
        return Stream.of(
                Arguments.of("startup event",               "T00001-0", "local",          EasyEventTypeEnum.REINSTALL_EXTENSION, true),
                Arguments.of("reinstall (not startup)",     "T00001-0", "local",          EasyEventTypeEnum.REINSTALL_EXTENSION, false),
                Arguments.of("uninstall",                   "T00001-0", "local",          EasyEventTypeEnum.UNINSTALL_EXTENSION,  false),
                Arguments.of("install on backoffice node",  "T00001-1", "backoffice",     EasyEventTypeEnum.INSTALL_EXTENSION,   false),
                Arguments.of("install on api node",         "T00001-0", "api",            EasyEventTypeEnum.INSTALL_EXTENSION,   false),
                Arguments.of("install on accstorefront",    "T00001-2", "accstorefront",  EasyEventTypeEnum.INSTALL_EXTENSION,   false)
        );
    }

    @ParameterizedTest(name = "configure() throws EasyExtensionTaskConfigurationException for: {0}")
    @MethodSource("exceptionScenarios")
    @DisplayName("configure() throws EasyExtensionTaskConfigurationException for unsupported event type / node type combinations")
    void configure_unsupportedScenario_throwsConfigurationException(
            final String description,
            final String eventCode,
            final String nodeType,
            final EasyEventTypeEnum eventType,
            final boolean startup) {

        final EasyLocalEventModel localEvent = buildLocalEvent(eventCode, nodeType, eventType, startup);

        assertThrows(EasyExtensionTaskConfigurationException.class,
                () -> easyCopyExtensionTaskConfigurer.configure(localEvent),
                "Expected EasyExtensionTaskConfigurationException for: " + description);
    }

    /**
     * The node type for the "backgroundProcessing" case is read from live configuration
     * so the stream is instance-level; the test method handles the config lookup inline.
     */
    static Stream<Arguments> successScenarios() {
        return Stream.of(
                Arguments.of("install on local node",                "T00001-0", "local",            EasyEventTypeEnum.INSTALL_EXTENSION),
                Arguments.of("install on backgroundProcessing node", "T00001-3", "USE_CONFIG",        EasyEventTypeEnum.INSTALL_EXTENSION)
        );
    }

    @ParameterizedTest(name = "configure() returns EXTENSIONCOPY task for: {0}")
    @MethodSource("successScenarios")
    @DisplayName("configure() returns a task with type EXTENSIONCOPY for supported install scenarios")
    void configure_supportedInstallScenario_returnsExtensionCopyTask(
            final String description,
            final String eventCode,
            final String nodeTypePlaceholder,
            final EasyEventTypeEnum eventType) throws EasyExtensionTaskConfigurationException {

        // Resolve "USE_CONFIG" placeholder to the live master node group
        final String nodeType = "USE_CONFIG".equals(nodeTypePlaceholder)
                ? configurationService.getConfiguration().getString("easy.master.nodegroup")
                : nodeTypePlaceholder;

        final EasyLocalEventModel localEvent = buildLocalEvent(eventCode, nodeType, eventType, false);

        assertEquals(EasyExtensionTaskType.EXTENSIONCOPY,
                easyCopyExtensionTaskConfigurer.configure(localEvent).getType(),
                "Expected EXTENSIONCOPY task type for: " + description);
    }
}
