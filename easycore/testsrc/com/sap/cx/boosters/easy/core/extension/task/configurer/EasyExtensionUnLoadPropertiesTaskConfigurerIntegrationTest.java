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
@DisplayName("EasyExtensionUnLoadPropertiesTaskConfigurer Integration Tests")
class EasyExtensionUnLoadPropertiesTaskConfigurerIntegrationTest extends AbstractTaskConfigurerIntegrationTest {

    @Resource
    private EasyExtensionTaskConfigurer easyUnloadPropertiesExtensionTaskConfigurer;

    static Stream<Arguments> exceptionScenarios() {
        return Stream.of(
                Arguments.of("startup (reinstall, startup=true)", "T00001-0", null, EasyEventTypeEnum.REINSTALL_EXTENSION, true),
                Arguments.of("reinstall (not startup)",           "T00001-0", null, EasyEventTypeEnum.REINSTALL_EXTENSION, false),
                Arguments.of("install",           "T00001-0", null, EasyEventTypeEnum.INSTALL_EXTENSION, false)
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
                () -> easyUnloadPropertiesExtensionTaskConfigurer.configure(localEvent),
                "Expected EasyExtensionTaskConfigurationException for: " + description);
    }

    static Stream<Arguments> successScenarios() {
        return Stream.of(
                Arguments.of("uninstall", "T00001-0", null, EasyEventTypeEnum.UNINSTALL_EXTENSION, false)
        );
    }

    @ParameterizedTest(name = "configure() returns UNLOADPROPERTIES task for: {0}")
    @MethodSource("successScenarios")
    @DisplayName("configure() returns a task with type UNLOADPROPERTIES for supported event types")
    void configure_supportedScenario_returnsUnloadPropertiesTask(
            final String description,
            final String eventCode,
            final String nodeType,
            final EasyEventTypeEnum eventType,
            final boolean startup) throws EasyExtensionTaskConfigurationException {

        final EasyLocalEventModel localEvent = buildLocalEvent(eventCode, nodeType, eventType, startup);

        assertEquals(EasyExtensionTaskType.UNLOADPROPERTIES,
                easyUnloadPropertiesExtensionTaskConfigurer.configure(localEvent).getType(),
                "Expected UNLOADPROPERTIES task type for: " + description);
    }
}
