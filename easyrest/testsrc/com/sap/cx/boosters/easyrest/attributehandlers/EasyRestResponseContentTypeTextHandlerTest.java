/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.enums.ResponseContentType;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import jakarta.ws.rs.core.MediaType;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Unit tests for {@link EasyRestResponseContentTypeTextHandler}.
 */
@UnitTest
public class EasyRestResponseContentTypeTextHandlerTest {

    private EasyRestResponseContentTypeTextHandler handler;
    private EasyRestModel model;

    @Before
    public void setUp() {
        handler = new EasyRestResponseContentTypeTextHandler();
        model = new EasyRestModel();
    }

    @Test
    public void get_whenContentTypeIsNull_returnsNull() {
        model.setContentType(null);
        assertNull(handler.get(model));
    }

    @Test
    public void get_whenJson_returnsApplicationJson() {
        model.setContentType(ResponseContentType.JSON);
        assertEquals(MediaType.APPLICATION_JSON, handler.get(model));
    }

    @Test
    public void get_whenXml_returnsApplicationXml() {
        model.setContentType(ResponseContentType.XML);
        assertEquals(MediaType.APPLICATION_XML, handler.get(model));
    }

    @Test
    public void get_whenText_returnsTextPlain() {
        model.setContentType(ResponseContentType.TEXT);
        assertEquals(MediaType.TEXT_PLAIN, handler.get(model));
    }

    @Test
    public void get_whenHtml_returnsTextHtml() {
        model.setContentType(ResponseContentType.HTML);
        assertEquals(MediaType.TEXT_HTML, handler.get(model));
    }

    @Test
    public void get_whenStream_returnsApplicationOctetStream() {
        model.setContentType(ResponseContentType.STREAM);
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, handler.get(model));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void set_throwsUnsupportedOperationException() {
        handler.set(model, MediaType.APPLICATION_JSON);
    }
}

