/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.util.http;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link EasyRestServletRequestWrapper}.
 */
@UnitTest
public class EasyRestServletRequestWrapperTest {

    @Test
    public void getBody_returnsBodyAsUtf8String() throws IOException {
        final String content = "Hello World with UTF-8: éàü";
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent(content.getBytes(StandardCharsets.UTF_8));

        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        assertEquals(content, wrapper.getBody());
    }

    @Test
    public void getBody_withEmptyBody_returnsEmptyString() throws IOException {
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent(new byte[0]);

        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        assertEquals("", wrapper.getBody());
    }

    @Test
    public void getInputStream_canBeReadMultipleTimes() throws IOException {
        final String content = "repeated read test";
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent(content.getBytes(StandardCharsets.UTF_8));

        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);

        // First read
        InputStream is1 = wrapper.getInputStream();
        String first = new String(is1.readAllBytes(), StandardCharsets.UTF_8);

        // Second read (should return same content — stream is backed by a byte array)
        InputStream is2 = wrapper.getInputStream();
        String second = new String(is2.readAllBytes(), StandardCharsets.UTF_8);

        assertEquals(content, first);
        assertEquals(content, second);
    }

    @Test
    public void getReader_returnsReaderWithCorrectContent() throws IOException {
        final String content = "reader test content";
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent(content.getBytes(StandardCharsets.UTF_8));

        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);

        try (BufferedReader reader = wrapper.getReader()) {
            String line = reader.readLine();
            assertEquals(content, line);
        }
    }

    @Test
    public void getInputStream_isFinished_returnsFalse() throws IOException {
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent("data".getBytes(StandardCharsets.UTF_8));

        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        assertFalse(wrapper.getInputStream().isFinished());
    }

    @Test
    public void getInputStream_isReady_returnsFalse() throws IOException {
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent("data".getBytes(StandardCharsets.UTF_8));

        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        assertFalse(wrapper.getInputStream().isReady());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void getInputStream_setReadListener_throwsUnsupported() throws IOException {
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent("data".getBytes(StandardCharsets.UTF_8));

        EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        wrapper.getInputStream().setReadListener(null);
    }
}

