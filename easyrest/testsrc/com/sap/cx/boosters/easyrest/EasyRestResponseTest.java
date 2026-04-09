/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link EasyRestResponse}.
 */
@UnitTest
public class EasyRestResponseTest {

    @Test
    public void defaultState_allFieldsAreNull() {
        EasyRestResponse response = new EasyRestResponse();
        assertNull(response.getResponseCode());
        assertNull(response.getBody());
        assertNull(response.getHeaders());
        assertNull(response.getStream());
    }

    @Test
    public void setResponseCode_storesAndReturnsCode() {
        EasyRestResponse response = new EasyRestResponse();
        response.setResponseCode(200);
        assertEquals(Integer.valueOf(200), response.getResponseCode());
    }

    @Test
    public void setBody_storesAndReturnsBody() {
        EasyRestResponse response = new EasyRestResponse();
        response.setBody("hello");
        assertEquals("hello", response.getBody());
    }

    @Test
    public void setBody_threadSafe_lastWriteWins() throws InterruptedException {
        EasyRestResponse response = new EasyRestResponse();
        Thread t1 = new Thread(() -> response.setBody("body1"));
        Thread t2 = new Thread(() -> response.setBody("body2"));
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        // Either body1 or body2, but never null / exception
        assertNotNull(response.getBody());
    }

    @Test
    public void setHeaders_storesAndReturnsHeaders() {
        EasyRestResponse response = new EasyRestResponse();
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        response.setHeaders(headers);

        assertNotNull(response.getHeaders());
        assertEquals("application/json", response.getHeaders().get("Content-Type"));
    }

    @Test
    public void setStream_storesAndReturnsStream() {
        EasyRestResponse response = new EasyRestResponse();
        InputStream is = new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8));
        response.setStream(is);
        assertSame(is, response.getStream());
    }

    @Test
    public void toMap_containsAllKeys() {
        EasyRestResponse response = new EasyRestResponse();
        response.setResponseCode(201);
        response.setBody("created");

        Map<String, Object> map = response.toMap();
        assertTrue(map.containsKey("headers"));
        assertTrue(map.containsKey("body"));
        assertTrue(map.containsKey("responseCode"));
        assertTrue(map.containsKey("stream"));

        assertEquals(Integer.valueOf(201), map.get("responseCode"));
        assertEquals("created", map.get("body"));
    }

    @Test
    public void toString_containsCodeAndBody() {
        EasyRestResponse response = new EasyRestResponse();
        response.setResponseCode(404);
        response.setBody("not found");

        String str = response.toString();
        assertTrue(str.contains("404"));
        assertTrue(str.contains("not found"));
    }
}

