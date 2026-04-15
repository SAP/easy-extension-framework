/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.cache.EasyRestExecutionCacheManager;
import com.sap.cx.boosters.easyrest.dao.EasyRestDao;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
@ExtendWith(MockitoExtension.class)
class EasyRestServiceUnitTest {

    @InjectMocks
    private DefaultEasyRestService service;

    @Mock
    private EasyRestDao easyrestDaoImpl;

    @Mock
    @SuppressWarnings("unused")
    private CacheRegionProvider cacheRegionProvider;

    @Mock
    private EasyConfigurationHelper easyConfigurationHelper;

    @Mock
    private EasyRestExecutionCacheManager cacheManager;

    @Mock
    private EasyRestModel easyRestModel;

    // ── isValidJSON ──────────────────────────────────────────────────────────

    static Stream<Arguments> isValidJsonCases() {
        return Stream.of(
                Arguments.of("null",              null,                    false),
                Arguments.of("empty string",      "",                      false),
                Arguments.of("blank string",      "   ",                   false),
                Arguments.of("plain string",      "not-json-at-all",       false),
                Arguments.of("invalid JSON",      "{\"key\":\"unclosed}",  false),
                Arguments.of("valid JSON object", "{\"key\":\"value\"}",   true),
                Arguments.of("valid JSON array",  "[1,2,3]",               true)
        );
    }

    @ParameterizedTest(name = "[{index}] {0} → {2}")
    @MethodSource("isValidJsonCases")
    void isValidJSON_returnsExpectedResult(final String label, final String input, final boolean expected) {
        assertEquals(expected, service.isValidJSON(input), label);
    }

    // ── isValidXML ──────────────────────────────────────────────────────────

    static Stream<Arguments> isValidXmlCases() {
        return Stream.of(
                Arguments.of("null (no content to validate)", null,                              true),
                Arguments.of("well-formed XML",               "<root><child>text</child></root>", true),
                Arguments.of("malformed XML",                 "<root><unclosed>",                false),
                Arguments.of("empty string",                  "",                                false)
        );
    }

    @ParameterizedTest(name = "[{index}] {0} → {2}")
    @MethodSource("isValidXmlCases")
    void isValidXML_returnsExpectedResult(final String label, final String input, final boolean expected) {
        assertEquals(expected, service.isValidXML(input), label);
    }

    // ── executeByScript on model-T ──────────────────────────────────────────

    @Test
    void executeByScript_onModelT_throwsUnsupportedOperation() {
        when(easyConfigurationHelper.isDeployedOnModelT()).thenReturn(true);
        final EasyRestContext ctx = new EasyRestContext();
        ctx.setEasyRest(easyRestModel);
        assertThrows(UnsupportedOperationException.class,
                () -> service.executeByScript("return 'OK'", ctx));
    }

    // ── executeBySpring with no cache (TTL disabled) ─────────────────────────
    // When cacheManager returns null the service falls through to executeInternal,
    // which tries to look up a Spring bean from the Registry.  With no real
    // application context the lookup fails and the service wraps the error in a
    // 500 response rather than propagating the exception.

    @Test
    void executeBySpring_whenCacheIsNull_returnsFallback500Response() {
        when(cacheManager.getCache(easyRestModel)).thenReturn(null);

        final EasyRestContext ctx = new EasyRestContext();
        ctx.setEasyRest(easyRestModel);
        ctx.setParameters(Map.of());
        ctx.setPathParameters(Map.of());

        final EasyRestResponse response = service.executeBySpring("nonExistentBean", ctx);

        assertNotNull(response, "Response must not be null");
        assertEquals(500, response.getResponseCode(), "Should return 500 when bean not found");
    }

    // ── getAllEasyRests ──────────────────────────────────────────────────────

    @Test
    void getAllEasyRests_delegatesToDao() {
        when(easyrestDaoImpl.findAllEasyRests()).thenReturn(List.of(easyRestModel));

        final List<EasyRestModel> result = service.getAllEasyRests();

        assertEquals(1, result.size());
        verify(easyrestDaoImpl, times(1)).findAllEasyRests();
    }
}
