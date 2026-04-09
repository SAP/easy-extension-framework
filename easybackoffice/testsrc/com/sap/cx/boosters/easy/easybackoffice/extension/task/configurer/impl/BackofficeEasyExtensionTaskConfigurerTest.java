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
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

/**
 * Unit tests for {@link BackofficeEasyExtensionTaskConfigurer}.
 */
@UnitTest
public class BackofficeEasyExtensionTaskConfigurerTest {

    @InjectMocks
    private BackofficeEasyExtensionTaskConfigurer configurer;

    @Mock
    private BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil;

    @Mock
    private ModelService modelService;

    @Before
    public void setUp() throws Exception {
        openMocks(this).close();
        doReturn(mock(EasyExtensionTaskModel.class)).when(modelService).create(EasyExtensionTaskModel.class);
    }

    @Test
    public void testConfigureThrowsWhenBackofficeIsDisabled() {
        // given - backoffice is disabled on this node
        doReturn(false).when(backofficeEasyExtensionTaskUtil).isBackofficeContextAvailable();

        EasyLocalEventModel event = mock(EasyLocalEventModel.class);

        // when - should throw before delegating to super
        assertThrows(EasyExtensionTaskConfigurationException.class, () -> configurer.configure(event));
    }

    @Test
    public void testConfigure() throws EasyExtensionTaskConfigurationException {
        // given - backoffice is available
        doReturn(true).when(backofficeEasyExtensionTaskUtil).isBackofficeContextAvailable();

        EasyLocalEventModel event = mock(EasyLocalEventModel.class);
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        doReturn(globalEvent).when(event).getGlobalEvent();
        doReturn(mock(EasyRepositoryModel.class)).when(globalEvent).getRepository();

            configurer.configure(event);
    }
}
