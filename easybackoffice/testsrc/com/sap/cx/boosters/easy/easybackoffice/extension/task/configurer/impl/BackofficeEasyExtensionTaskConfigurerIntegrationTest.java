/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.configurer.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.configurer.EasyExtensionTaskConfigurer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Integration tests for {@link BackofficeEasyExtensionTaskConfigurer}.
 */
@IntegrationTest
@Transactional
@DisplayName("BackofficeEasyExtensionTaskConfigurer Integration Tests")
class BackofficeEasyExtensionTaskConfigurerIntegrationTest extends ServicelayerJUnit5BaseTest {

    @Resource
    private EasyExtensionTaskConfigurer easyBackofficeConfigUpdateExtensionTaskConfigurer;

    @ParameterizedTest(name = "[{index}] eventType={0}, startup={1}, code={2}")
    @MethodSource("validEventProvider")
    @DisplayName("configure() should return non-null task for valid (non-uninstall) events")
    void configure_validEvent_shouldReturnNonNullTask(EasyEventTypeEnum eventType, boolean startup, String code)
            throws EasyExtensionTaskConfigurationException {
        // given
        final EasyLocalEventModel event = buildLocalEvent(eventType, startup, code);

        // when / then
        assertNotNull(easyBackofficeConfigUpdateExtensionTaskConfigurer.configure(event),
                "configure() must return a non-null task model");
    }

    static Stream<Arguments> validEventProvider() {
        return Stream.of(
                Arguments.of(EasyEventTypeEnum.INSTALL_EXTENSION,   false, "BO-T-001-1"),
                Arguments.of(EasyEventTypeEnum.REINSTALL_EXTENSION, true,  "BO-T-001-2"),
                Arguments.of(EasyEventTypeEnum.REINSTALL_EXTENSION, false, "BO-T-001-3")
        );
    }

    @Test
    @DisplayName("configure() should throw EasyExtensionTaskConfigurationException for UNINSTALL_EXTENSION events")
    void configure_uninstallEvent_shouldThrow() {
        // given - Backoffice Configuration update is not applicable for uninstallation
        final EasyLocalEventModel event = buildLocalEvent(EasyEventTypeEnum.UNINSTALL_EXTENSION, false, "BO-T-001-4");

        // when / then
        assertThrows(EasyExtensionTaskConfigurationException.class,
                () -> easyBackofficeConfigUpdateExtensionTaskConfigurer.configure(event),
                "configure() must throw for UNINSTALL_EXTENSION events");
    }

    private EasyLocalEventModel buildLocalEvent(EasyEventTypeEnum type, boolean startup, String localCode) {
        final EasyEventModel globalEvent = new EasyEventModel();
        globalEvent.setCode("BO-T-001");
        globalEvent.setType(type);
        globalEvent.setStartup(startup);

        final EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setCode(localCode);
        localEvent.setNodeType("local");
        localEvent.setGlobalEvent(globalEvent);
        return localEvent;
    }
}
