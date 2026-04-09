/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.enums.CacheControl;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * Unit tests for {@link EasyRestResponseCacheControlConfigurationHandler}.
 */
@UnitTest
public class EasyRestResponseCacheControlConfigurationHandlerTest {

    private EasyRestResponseCacheControlConfigurationHandler handler;
    private EasyRestModel model;

    @Before
    public void setUp() {
        handler = new EasyRestResponseCacheControlConfigurationHandler();
        model = new EasyRestModel();
    }

    @Test
    public void get_whenCacheControlIsNull_returnsNoCache() {
        model.setCacheControl(null);
        assertEquals("no-cache", handler.get(model));
    }

    @Test
    public void get_whenNoCache_returnsNoCache() {
        model.setCacheControl(CacheControl.NO_CACHE);
        assertEquals("no-cache", handler.get(model));
    }

    @Test
    public void get_whenNoStore_returnsNoStore() {
        model.setCacheControl(CacheControl.NO_STORE);
        assertEquals("no-store", handler.get(model));
    }

    @Test
    public void get_whenPrivateWithoutMaxAge_returnsPrivate() {
        model.setCacheControl(CacheControl.PRIVATE);
        model.setCacheControlMaxAge(null);
        assertEquals("private", handler.get(model));
    }

    @Test
    public void get_whenPrivateWithZeroMaxAge_returnsPrivate() {
        model.setCacheControl(CacheControl.PRIVATE);
        model.setCacheControlMaxAge(0);
        assertEquals("private", handler.get(model));
    }

    @Test
    public void get_whenPrivateWithPositiveMaxAge_returnsPrivateWithMaxAge() {
        model.setCacheControl(CacheControl.PRIVATE);
        model.setCacheControlMaxAge(300);
        assertEquals("private, max-age=300", handler.get(model));
    }

    @Test
    public void get_whenPublicWithoutMaxAge_returnsPublic() {
        model.setCacheControl(CacheControl.PUBLIC);
        model.setCacheControlMaxAge(null);
        assertEquals("public", handler.get(model));
    }

    @Test
    public void get_whenPublicWithZeroMaxAge_returnsPublic() {
        model.setCacheControl(CacheControl.PUBLIC);
        model.setCacheControlMaxAge(0);
        assertEquals("public", handler.get(model));
    }

    @Test
    public void get_whenPublicWithPositiveMaxAge_returnsPublicWithMaxAge() {
        model.setCacheControl(CacheControl.PUBLIC);
        model.setCacheControlMaxAge(3600);
        assertEquals("public, max-age=3600", handler.get(model));
    }

    @Test
    public void get_neverReturnsNull() {
        for (CacheControl cc : CacheControl.values()) {
            model.setCacheControl(cc);
            assertNotNull("get() must not return null for CacheControl." + cc, handler.get(model));
        }
    }

    @Test(expected = UnsupportedOperationException.class)
    public void set_throwsUnsupportedOperationException() {
        handler.set(model, "no-cache");
    }
}

