/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.converters;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.http.MockHttpOutputMessage;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GroovyAwareJsonHttpMessageConverter}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("GroovyAwareJsonHttpMessageConverter Unit Tests")
class GroovyAwareJsonHttpMessageConverterTest {

    private GroovyAwareJsonHttpMessageConverter converter;

    @Mock
    private HttpMessageConverter<Object> jaxbConverter;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        when(jaxbConverter.getSupportedMediaTypes()).thenReturn(List.of(MediaType.APPLICATION_XML));
        converter = new GroovyAwareJsonHttpMessageConverter(jaxbConverter, objectMapper);
    }

    // ── canRead ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("canRead()")
    class CanRead {

        @Test
        @DisplayName("should return true for a WsDTO class with APPLICATION_JSON")
        void canRead_wsDTOClassWithJson_returnsTrue() {
            assertTrue(converter.canRead(SampleWsDTO.class, MediaType.APPLICATION_JSON));
        }

        @Test
        @DisplayName("should return false for a WsDTO class with APPLICATION_XML (delegates to jaxbConverter)")
        void canRead_wsDTOClassWithXml_delegatesToJaxbConverter() {
            when(jaxbConverter.canRead(SampleWsDTO.class, MediaType.APPLICATION_XML)).thenReturn(false);
            assertFalse(converter.canRead(SampleWsDTO.class, MediaType.APPLICATION_XML));
            verify(jaxbConverter).canRead(SampleWsDTO.class, MediaType.APPLICATION_XML);
        }

        @ParameterizedTest(name = "[{index}] class={0}, mediaType={1} → delegates to jaxbConverter")
        @MethodSource("nonWsDTOReadScenarios")
        @DisplayName("should delegate to jaxbConverter for non-WsDTO classes")
        void canRead_nonWsDTOClass_delegatesToJaxbConverter(Class<?> clazz, MediaType mediaType, boolean jaxbResult) {
            when(jaxbConverter.canRead(clazz, mediaType)).thenReturn(jaxbResult);
            assertEquals(jaxbResult, converter.canRead(clazz, mediaType));
            verify(jaxbConverter).canRead(clazz, mediaType);
        }

        static Stream<Arguments> nonWsDTOReadScenarios() {
            return Stream.of(
                    Arguments.of(String.class,  MediaType.APPLICATION_XML,  true),
                    Arguments.of(String.class,  MediaType.APPLICATION_JSON, false),
                    Arguments.of(Integer.class, MediaType.APPLICATION_XML,  false)
            );
        }

    }

    // ── canWrite ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("canWrite()")
    class CanWrite {

        @Test
        @DisplayName("should return true for a WsDTO class with APPLICATION_JSON")
        void canWrite_wsDTOClassWithJson_returnsTrue() {
            assertTrue(converter.canWrite(SampleWsDTO.class, MediaType.APPLICATION_JSON));
        }

        @Test
        @DisplayName("should return false for a WsDTO class with APPLICATION_XML (delegates to jaxbConverter)")
        void canWrite_wsDTOClassWithXml_delegatesToJaxbConverter() {
            when(jaxbConverter.canWrite(SampleWsDTO.class, MediaType.APPLICATION_XML)).thenReturn(false);
            assertFalse(converter.canWrite(SampleWsDTO.class, MediaType.APPLICATION_XML));
            verify(jaxbConverter).canWrite(SampleWsDTO.class, MediaType.APPLICATION_XML);
        }

        @ParameterizedTest(name = "[{index}] class={0}, mediaType={1} → delegates to jaxbConverter")
        @MethodSource("nonWsDTOWriteScenarios")
        @DisplayName("should delegate to jaxbConverter for non-WsDTO classes")
        void canWrite_nonWsDTOClass_delegatesToJaxbConverter(Class<?> clazz, MediaType mediaType, boolean jaxbResult) {
            when(jaxbConverter.canWrite(clazz, mediaType)).thenReturn(jaxbResult);
            assertEquals(jaxbResult, converter.canWrite(clazz, mediaType));
            verify(jaxbConverter).canWrite(clazz, mediaType);
        }

        static Stream<Arguments> nonWsDTOWriteScenarios() {
            return Stream.of(
                    Arguments.of(String.class,  MediaType.APPLICATION_XML,  true),
                    Arguments.of(String.class,  MediaType.APPLICATION_JSON, false),
                    Arguments.of(Integer.class, MediaType.APPLICATION_XML,  false)
            );
        }
    }

    // ── getSupportedMediaTypes ────────────────────────────────────────────────

    @Nested
    @DisplayName("getSupportedMediaTypes()")
    class GetSupportedMediaTypes {

        @Test
        @DisplayName("should include APPLICATION_JSON")
        void includesApplicationJson() {
            assertTrue(converter.getSupportedMediaTypes().contains(MediaType.APPLICATION_JSON),
                    "Supported types should include APPLICATION_JSON");
        }

        @Test
        @DisplayName("should include media types from the jaxbConverter")
        void includesJaxbConverterTypes() {
            assertTrue(converter.getSupportedMediaTypes().contains(MediaType.APPLICATION_XML),
                    "Should include XML from jaxbConverter");
        }

        @Test
        @DisplayName("should not duplicate APPLICATION_JSON when jaxbConverter already declares it")
        void noDuplicateJson_whenJaxbAlreadyHasJson() {
            when(jaxbConverter.getSupportedMediaTypes())
                    .thenReturn(List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML));
            final GroovyAwareJsonHttpMessageConverter conv =
                    new GroovyAwareJsonHttpMessageConverter(jaxbConverter, objectMapper);

            final long jsonCount = conv.getSupportedMediaTypes().stream()
                    .filter(MediaType.APPLICATION_JSON::equals)
                    .count();
            assertEquals(1L, jsonCount, "APPLICATION_JSON should not be duplicated");
        }
    }

    // ── read() ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("read()")
    class Read {

        @Test
        @DisplayName("should deserialise JSON body into a WsDTO instance")
        void read_wsDTOWithJsonContentType_returnsDeserialised() throws IOException {
            // given
            final byte[] json = "{\"name\":\"test\",\"value\":42}".getBytes();
            final MockHttpInputMessage input = new MockHttpInputMessage(json);
            input.getHeaders().setContentType(MediaType.APPLICATION_JSON);

            // when
            final Object result = converter.read(SampleWsDTO.class, input);

            // then
            assertInstanceOf(SampleWsDTO.class, result);
            assertEquals("test", ((SampleWsDTO) result).getName());
            assertEquals(42, ((SampleWsDTO) result).getValue());
        }

        @Test
        @DisplayName("should delegate to jaxbConverter when content-type is not JSON")
        void read_nonJsonContentType_delegatesToJaxbConverter() throws IOException {
            // given
            final MockHttpInputMessage input = new MockHttpInputMessage(new byte[0]);
            input.getHeaders().setContentType(MediaType.APPLICATION_XML);
            final SampleWsDTO expected = new SampleWsDTO();
            when(jaxbConverter.read(SampleWsDTO.class, input)).thenReturn(expected);

            // when
            final Object result = converter.read(SampleWsDTO.class, input);

            // then
            assertSame(expected, result);
            verify(jaxbConverter).read(SampleWsDTO.class, input);
        }

        @Test
        @DisplayName("should delegate to jaxbConverter for non-WsDTO class even with JSON content-type")
        void read_nonWsDTOWithJson_delegatesToJaxbConverter() throws IOException {
            // given
            final MockHttpInputMessage input = new MockHttpInputMessage("\"hello\"".getBytes());
            input.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            when(jaxbConverter.read(String.class, input)).thenReturn("hello");

            // when
            final Object result = converter.read(String.class, input);

            // then
            assertEquals("hello", result);
            verify(jaxbConverter).read(String.class, input);
        }
    }

    // ── write() ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("write()")
    class Write {

        @Test
        @DisplayName("should serialise a WsDTO object as JSON")
        void write_wsDTOWithJson_writesJson() throws IOException {
            // given
            final SampleWsDTO dto = new SampleWsDTO();
            dto.setName("hello");
            dto.setValue(7);
            final MockHttpOutputMessage output = new MockHttpOutputMessage();

            // when
            converter.write(dto, MediaType.APPLICATION_JSON, output);

            // then
            final String body = output.getBodyAsString();
            assertTrue(body.contains("\"name\""), "JSON output should contain 'name' key");
            assertTrue(body.contains("hello"),    "JSON output should contain the name value");
            verifyNoInteractions(jaxbConverter);
        }

        @Test
        @DisplayName("should delegate to jaxbConverter for a WsDTO with non-JSON content-type")
        void write_wsDTOWithXml_delegatesToJaxbConverter() throws IOException {
            // given
            final SampleWsDTO dto = new SampleWsDTO();
            final MockHttpOutputMessage output = new MockHttpOutputMessage();

            // when
            converter.write(dto, MediaType.APPLICATION_XML, output);

            // then
            verify(jaxbConverter).write(dto, MediaType.APPLICATION_XML, output);
        }


        @Test
        @DisplayName("should delegate to jaxbConverter for a non-WsDTO object with JSON content-type")
        void write_nonWsDTOWithJson_delegatesToJaxbConverter() throws IOException {
            // given
            final MockHttpOutputMessage output = new MockHttpOutputMessage();

            // when
            converter.write("plain-string", MediaType.APPLICATION_JSON, output);

            // then
            verify(jaxbConverter).write("plain-string", MediaType.APPLICATION_JSON, output);
        }
    }

    // ── Stub WsDTO class ──────────────────────────────────────────────────────

    public static class SampleWsDTO {
        private String name;
        private int value;

        public String getName() { return name; }
        public void setName(final String name) { this.name = name; }
        public int getValue() { return value; }
        public void setValue(final int value) { this.value = value; }
    }
}

