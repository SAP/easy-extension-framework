/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.ui.WidgetInstance;
import com.hybris.cockpitng.core.util.CockpitProperties;
import com.hybris.cockpitng.util.CockpitSessionService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.zkoss.zk.ui.Execution;
import org.zkoss.zk.ui.Session;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasySessionWidgetInstanceRegistry}.
 */
@UnitTest
@DisplayName("EasySessionWidgetInstanceRegistry Unit Tests")
class EasySessionWidgetInstanceRegistryTest {

    private final Map<String, Object> attributes = new HashMap<>();

    private final Execution execution = mock(Execution.class);

    private final EasyBackofficeComponents components = mock(EasyBackofficeComponents.class);

    private final EasySessionWidgetInstanceRegistry registry = new EasySessionWidgetInstanceRegistry() {
        @Override
        protected Execution getExecution() {
            return execution;
        }
    };

    @BeforeEach
    void setUp() {
        final Session session = mock(Session.class);
        when(session.getAttribute(anyString())).thenAnswer(call -> attributes.get(call.<String>getArgument(0)));
        doAnswer(call -> attributes.put(call.getArgument(0), call.getArgument(1))).when(session).setAttribute(anyString(), any());
        when(execution.getSession()).thenReturn(session);
        final CockpitSessionService sessionService = mock(CockpitSessionService.class);
        when(sessionService.getWidgetInstanceMap()).thenReturn(new HashMap<>());
        final CockpitProperties properties = mock(CockpitProperties.class);
        when(properties.getProperty(anyString())).thenReturn("false");
        registry.setSessionService(sessionService);
        registry.setCockpitProperties(properties);
        registry.setEasyBackofficeComponents(components);
        when(components.getGeneration()).thenReturn(1L);
        registry.getWidgetInstanceMap().put("greeting", mock(WidgetInstance.class));
    }

    @Test
    @DisplayName("a page that is loaded again keeps its widgets if nothing was installed")
    void keepsWidgets() {
        assertEquals(1, registry.getWidgetInstanceMap().size());
    }

    @Test
    @DisplayName("after an installation, only a page that is loaded again gets new widgets")
    void newWidgetsAfterInstallation() {
        when(components.getGeneration()).thenReturn(2L);
        when(execution.isAsyncUpdate(null)).thenReturn(true);
        assertEquals(1, registry.getWidgetInstanceMap().size(), "An open page goes on");

        when(execution.isAsyncUpdate(null)).thenReturn(false);
        assertEquals(0, registry.getWidgetInstanceMap().size());
    }

}
