/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasySystemItemLockedInterceptorException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class EasyExtensionRemoveInterceptorTest {

    private EasyExtensionRemoveInterceptor interceptor;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    @Mock
    private InterceptorContext interceptorContext;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this).close();
        interceptor = new EasyExtensionRemoveInterceptor();
        interceptor.setConfigurationService(configurationService);
        lenient().when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    @Test
    void onRemove_systemExtension_lockingEnabled_throws() {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        final EasySystemGitRepositoryModel systemRepo = mock(EasySystemGitRepositoryModel.class);
        when(extension.getRepository()).thenReturn(systemRepo);
        when(extension.getId()).thenReturn("my-extension");
        when(configuration.getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)).thenReturn(true);

        assertThrows(EasySystemItemLockedInterceptorException.class,
                () -> interceptor.onRemove(extension, interceptorContext));
    }

    @Test
    void onRemove_systemExtension_lockingDisabled_proceeds() {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        final EasySystemGitRepositoryModel systemRepo = mock(EasySystemGitRepositoryModel.class);
        when(extension.getRepository()).thenReturn(systemRepo);
        when(configuration.getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)).thenReturn(false);

        assertDoesNotThrow(() -> interceptor.onRemove(extension, interceptorContext));
    }

    @Test
    void onRemove_nonSystemExtension_proceeds() {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        final EasyGitRepositoryModel gitRepo = mock(EasyGitRepositoryModel.class);
        when(extension.getRepository()).thenReturn(gitRepo);

        assertDoesNotThrow(() -> interceptor.onRemove(extension, interceptorContext));
    }
}
