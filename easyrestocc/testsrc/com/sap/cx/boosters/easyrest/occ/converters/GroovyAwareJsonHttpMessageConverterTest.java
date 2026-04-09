/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.converters;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;

import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GroovyAwareJsonHttpMessageConverter}.
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class GroovyAwareJsonHttpMessageConverterTest {

    private GroovyAwareJsonHttpMessageConverter converter;

    @Mock
    private HttpMessageConverter<Object> jaxbConverter;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Before
    public void setUp() {
        when(jaxbConverter.getSupportedMediaTypes()).thenReturn(List.of(MediaType.APPLICATION_XML));
        converter = new GroovyAwareJsonHttpMessageConverter(jaxbConverter, objectMapper);
    }

    // ── isWsDTOClass ──────────────────────────────────────────────────────────

    @Test
    public void canRead_wsDTOClassWithJson_returnsTrue() {
        assertTrue(converter.canRead(SampleWsDTO.class, MediaType.APPLICATION_JSON));
    }

    @Test
    public void canRead_nonWsDTOClass_delegatesToJaxbConverter() {
        when(jaxbConverter.canRead(String.class, MediaType.APPLICATION_XML)).thenReturn(true);
        assertTrue(converter.canRead(String.class, MediaType.APPLICATION_XML));
        verify(jaxbConverter).canRead(String.class, MediaType.APPLICATION_XML);
    }

    @Test
    public void canRead_nullClass_doesNotThrowNPE() {
        when(jaxbConverter.canRead(null, MediaType.APPLICATION_JSON)).thenReturn(false);
        assertFalse(converter.canRead(null, MediaType.APPLICATION_JSON));
    }

    @Test
    public void canWrite_wsDTOClassWithJson_returnsTrue() {
        assertTrue(converter.canWrite(SampleWsDTO.class, MediaType.APPLICATION_JSON));
    }

    @Test
    public void canWrite_nonWsDTOClass_delegatesToJaxbConverter() {
        when(jaxbConverter.canWrite(String.class, MediaType.APPLICATION_XML)).thenReturn(true);
        assertTrue(converter.canWrite(String.class, MediaType.APPLICATION_XML));
        verify(jaxbConverter).canWrite(String.class, MediaType.APPLICATION_XML);
    }

    // ── getSupportedMediaTypes ────────────────────────────────────────────────

    @Test
    public void getSupportedMediaTypes_includesApplicationJson() {
        List<MediaType> mediaTypes = converter.getSupportedMediaTypes();
        assertNotNull(mediaTypes);
        assertTrue("Supported types should include APPLICATION_JSON",
                mediaTypes.contains(MediaType.APPLICATION_JSON));
    }

    @Test
    public void getSupportedMediaTypes_includesJaxbConverterTypes() {
        List<MediaType> mediaTypes = converter.getSupportedMediaTypes();
        assertTrue("Should include XML from jaxbConverter",
                mediaTypes.contains(MediaType.APPLICATION_XML));
    }

    @Test
    public void getSupportedMediaTypes_noDuplicateJson_whenJaxbAlreadyHasJson() {
        when(jaxbConverter.getSupportedMediaTypes()).thenReturn(
                List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML));
        GroovyAwareJsonHttpMessageConverter conv =
                new GroovyAwareJsonHttpMessageConverter(jaxbConverter, objectMapper);

        long jsonCount = conv.getSupportedMediaTypes().stream()
                .filter(mt -> mt.equals(MediaType.APPLICATION_JSON))
                .count();
        assertEquals("APPLICATION_JSON should not be duplicated", 1L, jsonCount);
    }

    // ── isSimpleValue (tested via write indirectly via wrapValueRecursive) ────

    @Test
    public void isWsDTO_nullObject_returnsFalse() throws Exception {
        // Testing indirectly: write with null object delegates to jaxbConverter
        // because isWsDTO(null) = false
        org.springframework.mock.http.MockHttpOutputMessage output =
                new org.springframework.mock.http.MockHttpOutputMessage();
        converter.write(null, MediaType.APPLICATION_JSON, output);
        verify(jaxbConverter).write(null, MediaType.APPLICATION_JSON, output);
    }

    // ── Stub WsDTO class ──────────────────────────────────────────────────────

    public static class SampleWsDTO {
        private String name;
        private int value;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getValue() { return value; }
        public void setValue(int value) { this.value = value; }
    }
}

