/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.util.http;

import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.PK;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@UnitTest
@ExtendWith(MockitoExtension.class)
class EasyRestRequestHandlerTest {

    private static final PK SERVICE = PK.fromLong(1);

    @InjectMocks
    private EasyRestRequestHandler handler;
    @Mock
    private EasyRestService easyRestService;
    @Mock
    private ModelService modelService;
    @Mock
    private EasyRestModel easyRest;

    @BeforeEach
    void setUp() {
        final MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/easyrest/products");
        request.setServletPath("/products");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        when(easyRestService.getEasyRestsByPath("products"))
                .thenReturn(Map.of(new EasyRestPathMethod(HTTPMethods.POST, null, SERVICE), Map.of()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void getEasyRestForMethod_methodOfTheService_isFound() {
        when(modelService.get(SERVICE)).thenReturn(easyRest);

        assertSame(easyRest, handler.getEasyRestForMethod("POST"));
        assertNull(handler.getEasyRest(), "The request itself does not call the service");
    }

    @Test
    void getEasyRestForMethod_otherMethod_isNotFound() {
        assertNull(handler.getEasyRestForMethod("DELETE"));
        assertNull(handler.getEasyRestForMethod(null));
    }
}
