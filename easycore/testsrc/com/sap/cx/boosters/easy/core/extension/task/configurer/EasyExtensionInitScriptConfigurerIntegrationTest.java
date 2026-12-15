package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@IntegrationTest
@DisplayName("EasyExtensionInitScriptTaskConfigurer Integration Tests")
class EasyExtensionInitScriptConfigurerIntegrationTest extends AbstractTaskConfigurerIntegrationTest {

    @Resource
    private EasyExtensionTaskConfigurer easyInitScriptExtensionTaskConfigurer;

    static Stream<Arguments> exceptionScenarios() {
        return Stream.of(
                Arguments.of("uninstall (any node)", "T00001-0", null, EasyEventTypeEnum.UNINSTALL_EXTENSION, false)
        );
    }

    @ParameterizedTest(name = "configure() throws EasyExtensionTaskConfigurationException for: {0}")
    @MethodSource("exceptionScenarios")
    @DisplayName("configure() throws EasyExtensionTaskConfigurationException for unsupported event types")
    void configure_unsupportedScenario_throwsConfigurationException(
            final String description,
            final String eventCode,
            final String nodeType,
            final EasyEventTypeEnum eventType,
            final boolean startup) {

        final EasyLocalEventModel localEvent = buildLocalEvent(eventCode, nodeType, eventType, startup);

        assertThrows(EasyExtensionTaskConfigurationException.class,
                () -> easyInitScriptExtensionTaskConfigurer.configure(localEvent),
                "Expected EasyExtensionTaskConfigurationException for: " + description);
    }

    static Stream<Arguments> successScenarios() {
        return Stream.of(
                Arguments.of("startup (reinstall, startup=true)",          "T00001-0", "local",        EasyEventTypeEnum.REINSTALL_EXTENSION, true),
                Arguments.of("reinstall on local node (null nodeType)",    "T00001-0", null,            EasyEventTypeEnum.REINSTALL_EXTENSION, false),
                Arguments.of("install on local node",                      "T00001-0", "local",        EasyEventTypeEnum.INSTALL_EXTENSION,   false),
                Arguments.of("reinstall on backoffice node",               "T00001-1", "backoffice",   EasyEventTypeEnum.REINSTALL_EXTENSION, false),
                Arguments.of("install on api node",                        "T00001-0", "api",          EasyEventTypeEnum.INSTALL_EXTENSION,   false),
                Arguments.of("reinstall on api node",                      "T00001-0", "api",          EasyEventTypeEnum.REINSTALL_EXTENSION, false),
                Arguments.of("install on accstorefront node",              "T00001-2", "accstorefront",EasyEventTypeEnum.INSTALL_EXTENSION,   false),
                Arguments.of("reinstall on accstorefront node",            "T00001-2", "accstorefront",EasyEventTypeEnum.REINSTALL_EXTENSION, false)
        );
    }

    @ParameterizedTest(name = "configure() returns INITSCRIPT task for: {0}")
    @MethodSource("successScenarios")
    @DisplayName("configure() returns a task with type INITSCRIPT for supported event type / node type combinations")
    void configure_supportedScenario_returnsInitScriptTask(
            final String description,
            final String eventCode,
            final String nodeType,
            final EasyEventTypeEnum eventType,
            final boolean startup) throws EasyExtensionTaskConfigurationException {

        final EasyLocalEventModel localEvent = buildLocalEvent(eventCode, nodeType, eventType, startup);

        assertEquals(EasyExtensionTaskType.INITSCRIPT,
                easyInitScriptExtensionTaskConfigurer.configure(localEvent).getType(),
                "Expected INITSCRIPT task type for: " + description);
    }
}
