/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.interceptor;

import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.EnumMap;
import java.util.Map;

import static org.mockito.Mockito.*;

@UnitTest
class EasyExtensionLoadInterceptorTest {

    @InjectMocks
    private EasyExtensionLoadInterceptor interceptor;

    @Mock
    private ConfigurationService configurationService;
    @Mock
    private Configuration configuration;
    @Mock
    private InterceptorContext interceptorContext;

    @BeforeEach
    void setUp() throws Exception {
        interceptor = new EasyExtensionLoadInterceptor();
        MockitoAnnotations.openMocks(this).close();
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getString("hac.webroot", "")).thenReturn("/hac");
    }

    @Test
    void onLoad_iconBlank_setsDefaultIcon() throws Exception {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getIcon()).thenReturn("");
        when(extension.getRevision()).thenReturn(Map.of());

        interceptor.onLoad(extension, interceptorContext);

        verify(extension).setIcon("/hac/static/img/easy.png");
    }

    @Test
    void onLoad_iconNull_setsDefaultIcon() throws Exception {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getIcon()).thenReturn(null);
        when(extension.getRevision()).thenReturn(Map.of());

        interceptor.onLoad(extension, interceptorContext);

        verify(extension).setIcon("/hac/static/img/easy.png");
    }

    @Test
    void onLoad_iconAlreadySet_doesNotOverwrite() throws Exception {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getIcon()).thenReturn("https://custom.icon/img.png");
        when(extension.getRevision()).thenReturn(Map.of());

        interceptor.onLoad(extension, interceptorContext);

        verify(extension, never()).setIcon(anyString());
    }

    @Test
    void onLoad_nullLastInstalledRevisionWithInstalledRevision_backfillsLastInstalledRevision() throws Exception {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getIcon()).thenReturn("icon.png");
        when(extension.getLastInstalledRevision()).thenReturn(null);

        Map<ExtensionVersionType, String> revision = new EnumMap<>(ExtensionVersionType.class);
        revision.put(ExtensionVersionType.INSTALLED, "abc1234");
        when(extension.getRevision()).thenReturn(revision);

        interceptor.onLoad(extension, interceptorContext);

        verify(extension).setLastInstalledRevision("abc1234");
    }

    @Test
    void onLoad_nullLastInstalledRevisionWithoutInstalledRevision_doesNotBackfill() throws Exception {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getIcon()).thenReturn("icon.png");
        when(extension.getLastInstalledRevision()).thenReturn(null);
        when(extension.getRevision()).thenReturn(Map.of(ExtensionVersionType.AVAILABLE, "xyz9999"));

        interceptor.onLoad(extension, interceptorContext);

        verify(extension, never()).setLastInstalledRevision(anyString());
    }

    @Test
    void onLoad_lastInstalledRevisionPresent_doesNotOverwrite() throws Exception {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getIcon()).thenReturn("icon.png");
        when(extension.getLastInstalledRevision()).thenReturn("existing-rev");
        when(extension.getRevision()).thenReturn(Map.of(ExtensionVersionType.INSTALLED, "new-rev"));

        interceptor.onLoad(extension, interceptorContext);

        verify(extension, never()).setLastInstalledRevision(anyString());
    }

    @ParameterizedTest(name = "hacWebroot [{0}] produces correct default icon path")
    @ValueSource(strings = {"/hac", "", "/my-hac"})
    void onLoad_iconBlank_defaultIconUsesHacWebroot(String webroot) throws Exception {
        when(configuration.getString("hac.webroot", "")).thenReturn(webroot);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getIcon()).thenReturn(null);
        when(extension.getRevision()).thenReturn(Map.of());

        interceptor.onLoad(extension, interceptorContext);

        verify(extension).setIcon(webroot + "/static/img/easy.png");
    }
}
