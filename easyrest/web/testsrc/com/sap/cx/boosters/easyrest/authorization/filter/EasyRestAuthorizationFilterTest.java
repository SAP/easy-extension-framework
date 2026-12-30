/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.authorization.filter;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserGroupModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class EasyRestAuthorizationFilterTest {

    private final EasyRestAuthorizationFilter filter = new EasyRestAuthorizationFilter();
    private final EasyRestRequestHandler requestHandler = mock(EasyRestRequestHandler.class);
    private final EasyRestModel service = mock(EasyRestModel.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final MockFilterChain chain = new MockFilterChain();

    @BeforeEach
    void setUp() {
        filter.setEasyRestRequestHandler(requestHandler);
        when(service.getAuthenticationMethod()).thenReturn(AuthenticationMethod.NONE);
    }

    @Test
    void doFilter_requestWithoutService_goesOn() throws Exception {
        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
    }

    @Test
    void doFilter_openService_goesOn() throws Exception {
        when(requestHandler.getEasyRest()).thenReturn(service);

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
    }

    @Test
    void doFilter_groupsWithoutAuthenticationMethod_isRefused() throws Exception {
        final EasyRestGroupModel group = mock(EasyRestGroupModel.class);
        when(group.getAllowedAuthorities()).thenReturn(Set.of(mock(UserGroupModel.class)));
        when(service.getEasyRestGroup()).thenReturn(group);
        when(requestHandler.getEasyRest()).thenReturn(service);

        filter.doFilter(request, response, chain);

        assertEquals(403, response.getStatus());
        assertNull(chain.getRequest());
    }
}
