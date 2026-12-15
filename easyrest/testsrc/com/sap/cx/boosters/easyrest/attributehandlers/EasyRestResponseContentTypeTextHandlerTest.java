/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.enums.ResponseContentType;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import jakarta.ws.rs.core.MediaType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link EasyRestResponseContentTypeTextHandler}.
 */
@UnitTest
class EasyRestResponseContentTypeTextHandlerTest {

    private EasyRestResponseContentTypeTextHandler handler;
    private EasyRestModel model;

    @BeforeEach
    void setUp() {
        handler = new EasyRestResponseContentTypeTextHandler();
        model = new EasyRestModel();
    }

    // ── get(): contentType → media-type string ────────────────────────────────
    // Covers the null guard and every ResponseContentType value.

    static Stream<Arguments> contentTypeCases() {
        return Stream.of(
                Arguments.of(null,                          null),
                Arguments.of(ResponseContentType.JSON,      MediaType.APPLICATION_JSON),
                Arguments.of(ResponseContentType.XML,       MediaType.APPLICATION_XML),
                Arguments.of(ResponseContentType.TEXT,      MediaType.TEXT_PLAIN),
                Arguments.of(ResponseContentType.HTML,      MediaType.TEXT_HTML),
                Arguments.of(ResponseContentType.STREAM,    MediaType.APPLICATION_OCTET_STREAM)
        );
    }

    @ParameterizedTest(name = "[{index}] contentType={0} → {1}")
    @MethodSource("contentTypeCases")
    void get_returnsExpectedMediaType(final ResponseContentType contentType,
            final String expectedMediaType) {
        model.setContentType(contentType);
        assertEquals(expectedMediaType, handler.get(model));
    }

    // ── set(): always throws UnsupportedOperationException ───────────────────

    @Test
    void set_throwsUnsupportedOperationException() {
        assertThrows(UnsupportedOperationException.class,
                () -> handler.set(model, MediaType.APPLICATION_JSON));
    }
}
