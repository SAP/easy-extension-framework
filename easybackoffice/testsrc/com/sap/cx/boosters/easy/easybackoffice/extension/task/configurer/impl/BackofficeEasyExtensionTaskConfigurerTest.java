/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.configurer.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.BackofficeEasyExtensionTaskUtil;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for {@link BackofficeEasyExtensionTaskConfigurer}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("BackofficeEasyExtensionTaskConfigurer Unit Tests")
class BackofficeEasyExtensionTaskConfigurerTest {

    @InjectMocks
    private BackofficeEasyExtensionTaskConfigurer configurer;

    @Mock
    private BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil;

    @Mock
    private ModelService modelService;

    @Test
    @DisplayName("configure() should throw EasyExtensionTaskConfigurationException when backoffice is disabled")
    void testConfigureThrowsWhenBackofficeIsDisabled() {
        // given - backoffice is disabled on this node
        doReturn(false).when(backofficeEasyExtensionTaskUtil).isBackofficeContextAvailable();

        final EasyLocalEventModel event = mock(EasyLocalEventModel.class);

        // when / then - should throw before delegating to super
        assertThrows(EasyExtensionTaskConfigurationException.class,
                () -> configurer.configure(event),
                "Expected EasyExtensionTaskConfigurationException when backoffice context is unavailable");
    }

    @Test
    @DisplayName("configure() should succeed and delegate to super when backoffice is available")
    void testConfigureSucceedsWhenBackofficeIsAvailable() throws EasyExtensionTaskConfigurationException {
        // given - backoffice is available
        doReturn(true).when(backofficeEasyExtensionTaskUtil).isBackofficeContextAvailable();
        doReturn(mock(EasyExtensionTaskModel.class)).when(modelService).create(EasyExtensionTaskModel.class);

        final EasyLocalEventModel event = mock(EasyLocalEventModel.class);
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        doReturn(globalEvent).when(event).getGlobalEvent();
        doReturn(mock(EasyRepositoryModel.class)).when(globalEvent).getRepository();

        // when / then - should not throw
        configurer.configure(event);
    }
}
