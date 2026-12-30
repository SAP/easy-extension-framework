/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.util.http;

import de.hybris.bootstrap.annotations.UnitTest;
import jakarta.servlet.ServletInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link EasyRestServletRequestWrapper}.
 */
@UnitTest
class EasyRestServletRequestWrapperTest {

    // ── getBody(): content → expected body string ─────────────────────────────

    static Stream<Arguments> getBodyCases() {
        return Stream.of(
                Arguments.of("UTF-8 content with special characters",
                        "Hello World with UTF-8: éàü",
                        "Hello World with UTF-8: éàü"),
                Arguments.of("empty body",
                        "",
                        "")
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("getBodyCases")
    void getBody_returnsExpectedString(final String label,
            final String content,
            final String expected) throws IOException {
        final MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent(content.getBytes(StandardCharsets.UTF_8));

        final EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        assertEquals(expected, wrapper.getBody(), label);
    }

    @Test
    void getBody_upToTheLimit() throws IOException {
        final MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent("12345".getBytes(StandardCharsets.UTF_8));

        assertEquals("12345", new EasyRestServletRequestWrapper(mockRequest, 5).getBody());
    }

    @ParameterizedTest(name = "length known: {0}")
    @ValueSource(booleans = {true, false})
    void tooLargeBody_isRefused(final boolean lengthKnown) {
        final MockHttpServletRequest mockRequest = new MockHttpServletRequest() {
            @Override
            public long getContentLengthLong() {
                return lengthKnown ? super.getContentLengthLong() : -1;
            }
        };
        mockRequest.setContent("123456".getBytes(StandardCharsets.UTF_8));

        assertThrows(RequestBodyTooLargeException.class, () -> new EasyRestServletRequestWrapper(mockRequest, 5));
    }

    // ── getInputStream(): stream-state methods always return false ────────────

    static Stream<Arguments> streamStateCases() {
        return Stream.of(
                Arguments.of("isFinished() returns false",
                        (Function<ServletInputStream, Boolean>) ServletInputStream::isFinished),
                Arguments.of("isReady() returns false",
                        (Function<ServletInputStream, Boolean>) ServletInputStream::isReady)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("streamStateCases")
    void getInputStream_streamStateMethod_returnsFalse(final String label,
            final Function<ServletInputStream, Boolean> stateMethod) throws IOException {
        final MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent("data".getBytes(StandardCharsets.UTF_8));

        final EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        assertFalse(stateMethod.apply(wrapper.getInputStream()), label);
    }

    // ── getInputStream(): repeatable reads ───────────────────────────────────

    @Test
    void getInputStream_canBeReadMultipleTimes() throws IOException {
        final String content = "repeated read test";
        final MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent(content.getBytes(StandardCharsets.UTF_8));

        final EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);

        final InputStream is1 = wrapper.getInputStream();
        final String first = new String(is1.readAllBytes(), StandardCharsets.UTF_8);

        final InputStream is2 = wrapper.getInputStream();
        final String second = new String(is2.readAllBytes(), StandardCharsets.UTF_8);

        assertEquals(content, first,  "first read");
        assertEquals(content, second, "second read");
    }

    // ── getReader(): delegates to getInputStream() ────────────────────────────

    @Test
    void getReader_returnsReaderWithCorrectContent() throws IOException {
        final String content = "reader test content";
        final MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent(content.getBytes(StandardCharsets.UTF_8));

        final EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);

        try (BufferedReader reader = wrapper.getReader()) {
            assertEquals(content, reader.readLine());
        }
    }

    // ── getInputStream().setReadListener(): unsupported ───────────────────────

    @Test
    void getInputStream_setReadListener_throwsUnsupportedOperationException() throws IOException {
        final MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setContent("data".getBytes(StandardCharsets.UTF_8));

        final EasyRestServletRequestWrapper wrapper = new EasyRestServletRequestWrapper(mockRequest);
        assertThrows(UnsupportedOperationException.class,
                () -> wrapper.getInputStream().setReadListener(null));
    }
}
