/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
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
 * Unit tests for {@link EasyRestRequestDataFormatTextHandler}.
 */
@UnitTest
class EasyRestRequestDataFormatTextHandlerTest {

    private EasyRestRequestDataFormatTextHandler handler;
    private EasyRestModel model;

    @BeforeEach
    void setUp() {
        handler = new EasyRestRequestDataFormatTextHandler();
        model = new EasyRestModel();
    }

    // ── get(): format → media-type mapping ───────────────────────────────────

    static Stream<Arguments> formatToMediaTypeCases() {
        return Stream.of(
                Arguments.of(RequestDataFormat.JSON,      MediaType.APPLICATION_JSON),
                Arguments.of(RequestDataFormat.XML,       MediaType.APPLICATION_XML),
                Arguments.of(RequestDataFormat.FORM,      MediaType.APPLICATION_FORM_URLENCODED),
                Arguments.of(RequestDataFormat.MULTIPART, MediaType.MULTIPART_FORM_DATA),
                Arguments.of(RequestDataFormat.NONE,      null)
        );
    }

    @ParameterizedTest(name = "[{index}] format={0} → {1}")
    @MethodSource("formatToMediaTypeCases")
    void get_returnsExpectedMediaType(final RequestDataFormat format, final String expectedMediaType) {
        model.setFormat(format);
        assertEquals(expectedMediaType, handler.get(model));
    }

    // ── get(): null format throws NullPointerException ────────────────────────
    // The switch expression dereferences the enum value, so a null format
    // always causes an NPE — this is the defined behaviour of the switch.

    @Test
    void get_whenNullFormat_throwsNullPointerException() {
        model.setFormat(null);
        assertThrows(NullPointerException.class, () -> handler.get(model));
    }

    // ── set(): always throws UnsupportedOperationException ───────────────────

    @Test
    void set_throwsUnsupportedOperationException() {
        assertThrows(UnsupportedOperationException.class,
                () -> handler.set(model, MediaType.APPLICATION_JSON));
    }
}
