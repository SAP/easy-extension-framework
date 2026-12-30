/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.converters;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import de.hybris.bootstrap.annotations.UnitTest;
import groovy.lang.ExpandoMetaClass;
import groovy.lang.GroovyObjectSupport;
import groovy.lang.GroovySystem;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.http.MockHttpOutputMessage;

import java.io.IOException;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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
        lenient().when(jaxbConverter.getSupportedMediaTypes()).thenReturn(List.of(MediaType.APPLICATION_XML));
        converter = new GroovyAwareJsonHttpMessageConverter(jaxbConverter, objectMapper);
    }

    // ── canRead ───────────────────────────────────────────────────────────────

    // The platform only runs a test class that has a test outside of the nested classes
    @Test
    @DisplayName("should return true for a WsDTO class written in Groovy with APPLICATION_JSON")
    void canRead_groovyWsDTOClassWithJson_returnsTrue() {
        assertTrue(converter.canRead(NoteWsDTO.class, MediaType.APPLICATION_JSON));
    }

    @Nested
    @DisplayName("canRead()")
    class CanRead {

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
                    Arguments.of(SampleWsDTO.class, MediaType.APPLICATION_JSON, true),
                    Arguments.of(Integer.class, MediaType.APPLICATION_XML,  false)
            );
        }

    }

    // ── canWrite ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("canWrite()")
    class CanWrite {

        @Test
        @DisplayName("should return true for a WsDTO class written in Groovy with APPLICATION_JSON")
        void canWrite_groovyWsDTOClassWithJson_returnsTrue() {
            assertTrue(converter.canWrite(NoteWsDTO.class, MediaType.APPLICATION_JSON));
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
                    Arguments.of(SampleWsDTO.class, MediaType.APPLICATION_JSON, true),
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
        @DisplayName("should leave a WsDTO to SAP Commerce, which filters the texts of a request")
        void read_wsDTOWithJson_delegatesToJaxbConverter() throws IOException {
            final MockHttpInputMessage input = new MockHttpInputMessage("{}".getBytes());
            input.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            final SampleWsDTO expected = new SampleWsDTO();
            when(jaxbConverter.read(SampleWsDTO.class, input)).thenReturn(expected);

            assertSame(expected, converter.read(SampleWsDTO.class, input));
        }

        @Test
        @DisplayName("should deserialise JSON body into a WsDTO written in Groovy")
        void read_groovyWsDTOWithJson_returnsDeserialised() throws IOException {
            final MockHttpInputMessage input = new MockHttpInputMessage("{\"text\":\"test\"}".getBytes());
            input.getHeaders().setContentType(MediaType.APPLICATION_JSON);

            assertEquals("test", ((NoteWsDTO) converter.read(NoteWsDTO.class, input)).getText());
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
        @DisplayName("should leave a WsDTO without added properties to SAP Commerce")
        void write_wsDTOWithoutAddedProperties_delegatesToJaxbConverter() throws IOException {
            final SampleWsDTO dto = sample("hello");
            dto.setParts(List.of(sample("part")));
            final MockHttpOutputMessage output = new MockHttpOutputMessage();

            converter.write(dto, MediaType.APPLICATION_JSON, output);

            verify(jaxbConverter).write(dto, MediaType.APPLICATION_JSON, output);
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

    // ── write() with added properties ─────────────────────────────────────────

    @Nested
    @DisplayName("write() with properties that an extension added")
    class WriteAddedProperties {

        private final Date date = Date.from(Instant.parse("2026-12-29T10:15:30Z"));

        @BeforeEach
        void setUp() throws IOException {
            final ExpandoMetaClass metaClass = new ExpandoMetaClass(SampleWsDTO.class, true, true);
            metaClass.registerBeanProperty("label", null);
            metaClass.initialize();
            GroovySystem.getMetaClassRegistry().setMetaClass(SampleWsDTO.class, metaClass);
            // Like SAP Commerce: has its own format of dates and does not know the added properties
            final ObjectMapper platform = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL)
                    .setDateFormat(new SimpleDateFormat("'platform' yyyy"));
            lenient().doAnswer(invocation -> {
                platform.writeValue(invocation.<HttpOutputMessage>getArgument(2).getBody(), invocation.getArgument(0));
                return null;
            }).when(jaxbConverter).write(any(), any(), any());
        }

        @AfterEach
        void tearDown() {
            GroovySystem.getMetaClassRegistry().removeMetaClass(SampleWsDTO.class);
        }

        @Test
        @DisplayName("should add the property and leave everything else as SAP Commerce writes it")
        void addsProperty() throws IOException {
            final SampleWsDTO dto = labelled("ä", "new");
            dto.setCreated(date);

            assertJson("{'name':'ä','value':0,'created':'platform 2026','label':'new'}", dto);
        }

        @Test
        @DisplayName("should add the property to objects inside, also if one is there twice")
        void addsPropertyInside() throws IOException {
            final SampleWsDTO dto = sample("all");
            final SampleWsDTO part = labelled("part", "new");
            dto.setMain(part);
            dto.setParts(Arrays.asList(part, null, part));

            final String written = "{'name':'part','value':0,'label':'new'}";
            assertJson("{'name':'all','value':0,'main':" + written + ",'parts':[" + written + "," + written + "]}", withoutNulls(dto));
        }

        @Test
        @DisplayName("should write dates, objects and lists in an added property like the other ones")
        void addsObjects() throws IOException {
            assertJson("{'name':'a','value':0,'label':{'dates':['2026-12-29T10:15:30+0000'],'dto':{'name':'b','value':0}}}",
                    labelled("a", Map.of("dates", List.of(date), "dto", sample("b"))));
        }

        @Test
        @DisplayName("should not follow an object that contains itself")
        void containsItself() throws IOException {
            final SampleWsDTO dto = sample("a");
            label(dto, List.of(dto));

            assertJson("{'name':'a','value':0,'label':[{}]}", dto);
        }

        @Test
        @DisplayName("should write a WsDTO written in Groovy")
        void writesGroovyObject() throws IOException {
            final NoteWsDTO note = new NoteWsDTO();
            note.setText("hello");
            note.setAbout(labelled("a", "new"));

            assertJson("{'text':'hello','about':{'name':'a','value':0,'label':'new'}}", note);
        }

        /** The JSON of SAP Commerce has no empty elements in a list */
        private SampleWsDTO withoutNulls(final SampleWsDTO dto) throws IOException {
            lenient().doAnswer(invocation -> {
                final ObjectNode json = objectMapper.valueToTree(invocation.getArgument(0));
                strip(json);
                objectMapper.writeValue(invocation.<HttpOutputMessage>getArgument(2).getBody(), json);
                return null;
            }).when(jaxbConverter).write(any(), any(), any());
            return dto;
        }

        private void strip(final JsonNode json) {
            for (final Iterator<JsonNode> children = json.elements(); children.hasNext(); ) {
                final JsonNode child = children.next();
                if (child.isNull()) {
                    children.remove();
                } else {
                    strip(child);
                }
            }
        }

        private SampleWsDTO labelled(final String name, final Object label) {
            final SampleWsDTO dto = sample(name);
            label(dto, label);
            return dto;
        }

        private void label(final SampleWsDTO dto, final Object label) {
            GroovySystem.getMetaClassRegistry().getMetaClass(SampleWsDTO.class).setProperty(dto, "label", label);
        }

        private void assertJson(final String expected, final Object dto) throws IOException {
            final MockHttpOutputMessage output = new MockHttpOutputMessage();
            converter.write(dto, MediaType.APPLICATION_JSON, output);
            assertEquals(objectMapper.readTree(expected.replace('\'', '"')), objectMapper.readTree(output.getBodyAsBytes()));
            assertEquals(MediaType.APPLICATION_JSON, output.getHeaders().getContentType());
        }
    }

    private static SampleWsDTO sample(final String name) {
        final SampleWsDTO dto = new SampleWsDTO();
        dto.setName(name);
        return dto;
    }

    // ── Stub WsDTO classes ────────────────────────────────────────────────────

    /** Like the generated classes of SAP Commerce */
    public static class SampleWsDTO implements Serializable {
        public static final long serialVersionUID = 1L;

        private String name;
        private int value;
        private Date created;
        private SampleWsDTO main;
        private List<SampleWsDTO> parts;

        public String getName() { return name; }
        public void setName(final String name) { this.name = name; }
        public int getValue() { return value; }
        public void setValue(final int value) { this.value = value; }
        public Date getCreated() { return created; }
        public void setCreated(final Date created) { this.created = created; }
        public SampleWsDTO getMain() { return main; }
        public void setMain(final SampleWsDTO main) { this.main = main; }
        public List<SampleWsDTO> getParts() { return parts; }
        public void setParts(final List<SampleWsDTO> parts) { this.parts = parts; }
    }

    /** Each class written in Groovy is a GroovyObject */
    public static class NoteWsDTO extends GroovyObjectSupport {
        private String text;
        private SampleWsDTO about;

        public String getText() { return text; }
        public void setText(final String text) { this.text = text; }
        public SampleWsDTO getAbout() { return about; }
        public void setAbout(final SampleWsDTO about) { this.about = about; }
    }
}
