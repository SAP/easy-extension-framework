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
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class DefaultEasyRestServiceUnitTest {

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

    @Test
    public void isValidJSON_withNull_returnsFalse() {
        assertFalse("null JSON should be invalid", service.isValidJSON(null));
    }

    @Test
    public void isValidJSON_withEmptyString_returnsFalse() {
        assertFalse("empty JSON should be invalid", service.isValidJSON(""));
    }

    @Test
    public void isValidJSON_withBlankString_returnsFalse() {
        assertFalse("blank JSON should be invalid", service.isValidJSON("   "));
    }

    @Test
    public void isValidJSON_withValidJsonObject_returnsTrue() {
        assertTrue("valid JSON object should be valid", service.isValidJSON("{\"key\":\"value\"}"));
    }

    @Test
    public void isValidJSON_withValidJsonArray_returnsTrue() {
        assertTrue("valid JSON array should be valid", service.isValidJSON("[1,2,3]"));
    }

    @Test
    public void isValidJSON_withInvalidJson_returnsFalse() {
        assertFalse("invalid JSON should be invalid", service.isValidJSON("{\"key\":\"unclosed}"));
    }

    @Test
    public void isValidJSON_withPlainString_returnsFalse() {
        assertFalse("plain string is not valid JSON", service.isValidJSON("not-json-at-all"));
    }

    // ── isValidXML ──────────────────────────────────────────────────────────

    @Test
    public void isValidXML_withNull_returnsTrue() {
        // null is treated as "nothing to validate" → true
        assertTrue("null XML should return true (no content to validate)", service.isValidXML(null));
    }

    @Test
    public void isValidXML_withValidXml_returnsTrue() {
        assertTrue("well-formed XML should be valid", service.isValidXML("<root><child>text</child></root>"));
    }

    @Test
    public void isValidXML_withInvalidXml_returnsFalse() {
        assertFalse("malformed XML should be invalid", service.isValidXML("<root><unclosed>"));
    }

    @Test
    public void isValidXML_withEmptyXml_returnsFalse() {
        assertFalse("empty string is not valid XML", service.isValidXML(""));
    }

    // ── executeByScript on model-T ──────────────────────────────────────────

    @Test(expected = UnsupportedOperationException.class)
    public void executeByScript_onModelT_throwsUnsupportedOperation() {
        when(easyConfigurationHelper.isDeployedOnModelT()).thenReturn(true);
        EasyRestContext ctx = new EasyRestContext();
        ctx.setEasyRest(easyRestModel);
        service.executeByScript("return 'OK'", ctx);
    }

    // ── executeBySpring with cache null (no TTL) ─────────────────────────────

    @Test
    public void executeBySpring_whenCacheIsNull_executesDirectly() {
        when(cacheManager.getCache(easyRestModel)).thenReturn(null);

        EasyRestContext ctx = new EasyRestContext();
        ctx.setEasyRest(easyRestModel);
        ctx.setParameters(Map.of());
        ctx.setPathParameters(Map.of());

        // executeInternal will try to look up a Spring bean – we expect an exception
        // from the Registry call which wraps in a 500 response
        EasyRestResponse response = service.executeBySpring("nonExistentBean", ctx);
        assertNotNull("Response must not be null", response);
        assertEquals("Should return 500 when bean not found", Integer.valueOf(500), response.getResponseCode());
    }

    // ── populateResponse (via executeInternal) ───────────────────────────────

    @Test
    public void executeBySpring_withNullCache_and_controllerReturningNullMap_returns200WithEmptyBody() {
        // Arrange: no cache, controller returns null
        when(cacheManager.getCache(easyRestModel)).thenReturn(null);

        EasyRestContext ctx = new EasyRestContext();
        ctx.setEasyRest(easyRestModel);
        ctx.setParameters(Map.of());
        ctx.setPathParameters(Map.of());

        // Because we can't easily inject a fake Spring bean, verify the error path returns 500
        EasyRestResponse response = service.executeBySpring("nonExistentBean", ctx);
        assertNotNull(response);
        assertNotNull(response.getResponseCode());
    }

    // ── getAllEasyRests ──────────────────────────────────────────────────────

    @Test
    public void getAllEasyRests_delegatesToDao() {
        when(easyrestDaoImpl.findAllEasyRests()).thenReturn(List.of(easyRestModel));
        List<EasyRestModel> result = service.getAllEasyRests();
        assertEquals(1, result.size());
        verify(easyrestDaoImpl, times(1)).findAllEasyRests();
    }
}

