/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.security.filter;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.EasyRestCSRFTokenValidator;
import com.sap.cx.boosters.easyrest.service.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class EasyRestRequestValidatorFilterTest {

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({
            "/orders/1, 403",
            "/orders/swagger-ui/1, 403",
            "/swagger-ui/index.css, 200"
    })
    void doFilter_onlyThePageOfSwaggerNeedsNoToken(final String path, final int status) throws Exception {
        final EasyRestModel service = mock(EasyRestModel.class);
        when(service.isCsrf()).thenReturn(true);
        final EasyRestRequestHandler requestHandler = mock(EasyRestRequestHandler.class);
        when(requestHandler.getEasyRest()).thenReturn(service);
        when(requestHandler.findEasyRestByPath()).thenReturn(Map.of(mock(EasyRestPathMethod.class), Map.of()));
        final EasyRestCSRFTokenValidator tokenValidator = mock(EasyRestCSRFTokenValidator.class);
        when(tokenValidator.validate(any(), any())).thenReturn(false);
        final EasyRestRequestValidatorFilter filter = new EasyRestRequestValidatorFilter();
        filter.setRequestHandler(requestHandler);
        filter.setCsrfTokenValidator(tokenValidator);
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setServletPath(path);
        final MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(status, response.getStatus());
    }
}
