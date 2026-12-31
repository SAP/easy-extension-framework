/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.services.impl;

import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeConfigurationFiles;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEventListener;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.hybris.backoffice.events.ExternalEventCallback;
import com.hybris.cockpitng.core.config.CockpitConfigurationException;
import com.hybris.cockpitng.core.config.impl.DefaultCockpitConfigurationService;
import com.hybris.cockpitng.core.config.impl.jaxb.Config;
import com.hybris.cockpitng.core.config.impl.jaxb.Context;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
@DisplayName("DefaultBackofficeConfigUpdateService Unit Tests")
class DefaultBackofficeConfigUpdateServiceUnitTest {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultBackofficeConfigUpdateServiceUnitTest.class);

    private DefaultBackofficeConfigUpdateService backofficeConfigUpdateService;

    @BeforeEach
    void setUp() {
        backofficeConfigUpdateService = new DefaultBackofficeConfigUpdateService();
    }

    // -----------------------------------------------------------------------
    // parseConfiguration – happy path
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("parseConfiguration – valid input")
    class ParseConfigurationValidInput {

        @Test
        @DisplayName("should return a non-null Config object for valid XML")
        void testParseXmlConfiguration() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
            assertNotNull(config);
        }

        @Test
        @DisplayName("should parse exactly 1 top-level context and 2 child contexts")
        void testParseConfigurationReturnsCorrectContextCount() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());

            assertNotNull(config);
            assertEquals(1, config.getContext().size());
            assertEquals(2, config.getContext().getFirst().getContext().size());
        }

        @Test
        @DisplayName("the fields of the simple search are in their order")
        void testSimpleSearchFieldsAreParsedCorrectly() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());

            assertEquals(List.of("name", "springBean", "path"), namesOf(config.getContext().getFirst().getContext().getFirst()));
        }

        @Test
        @DisplayName("the fields of the advanced search keep their attributes")
        void testAdvancedSearchFieldsAreParsedCorrectly() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
            final Context advancedSearch = config.getContext().getFirst().getContext().get(1);

            assertEquals(List.of("name", "springBean"), namesOf(advancedSearch));
            assertEquals("true", fieldsOf(advancedSearch).getFirst().getAttribute("selected"));
        }
    }

    // -----------------------------------------------------------------------
    // parseConfiguration – invalid input (parameterised)
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("parseConfiguration – invalid input")
    class ParseConfigurationInvalidInput {

        @ParameterizedTest(name = "[{index}] input=''{0}'' should throw UnsupportedOperationException")
        @NullAndEmptySource
        @DisplayName("should throw UnsupportedOperationException for null or empty input")
        void testParseConfigurationThrowsOnNullOrEmptyString(String input) {
            assertThrows(UnsupportedOperationException.class,
                    () -> backofficeConfigUpdateService.parseConfiguration(input),
                    "Expected UnsupportedOperationException for input: " + input);
        }

        @ParameterizedTest(name = "[{index}] input=''{0}'' should throw IllegalArgumentException")
        @ValueSource(strings = {
                "<not-valid-config/>",
                "<root><unclosed>",
                "not-xml-at-all"
        })
        @DisplayName("should throw IllegalArgumentException for XML that is not a valid Config")
        void testParseConfigurationThrowsOnInvalidXml(String input) {
            assertThrows(IllegalArgumentException.class,
                    () -> backofficeConfigUpdateService.parseConfiguration(input),
                    "Expected IllegalArgumentException for invalid XML input: " + input);
        }
    }

    // -----------------------------------------------------------------------
    // updateConfiguration
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("a closed Backoffice does not get updates any more")
    void testDestroyUnregistersTheSameCallback() {
        final List<Object> callbacks = new ArrayList<>();
        backofficeConfigUpdateService.setBackofficeConfigurationUpdateEventListener(new BackofficeConfigurationUpdateEventListener() {
            @Override
            public void registerCallback(final ExternalEventCallback<BackofficeConfigurationUpdateEvent> callback) {
                callbacks.add(callback);
            }

            @Override
            public void unregisterCallback(final ExternalEventCallback<BackofficeConfigurationUpdateEvent> callback) {
                callbacks.remove(callback);
            }
        });
        backofficeConfigUpdateService.afterPropertiesSet();
        assertEquals(1, callbacks.size());

        backofficeConfigUpdateService.destroy();

        assertTrue(callbacks.isEmpty());
    }

    @Test
    @DisplayName("updateConfiguration(xml) should return true for valid Config XML")
    void testUpdateConfigurationFromXml() throws JAXBException, CockpitConfigurationException {
        backofficeConfigUpdateService.setCockpitConfigurationService(configurationService(new Config()));
        final String configXml = getConfig();
        LOG.info("Converted config XML: {}", configXml);
        assertTrue(backofficeConfigUpdateService.updateConfiguration(configXml));
    }

    // -----------------------------------------------------------------------
    // updateConfiguration of extensions
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("updateConfiguration – files of extensions")
    class UpdateConfigurationOfExtensions {

        private static final String FILE = "test-backoffice-config.xml";

        private final Config stored = new Config();

        @BeforeEach
        void setUp() throws CockpitConfigurationException {
            backofficeConfigUpdateService.setCockpitConfigurationService(configurationService(stored));
        }

        @Test
        @DisplayName("keeps the entries of other extensions for the same context")
        void keepsOtherExtensions() throws CockpitConfigurationException {
            assertTrue(backofficeConfigUpdateService.updateConfiguration("first", FILE, searchBy("Title", "one")));
            assertTrue(backofficeConfigUpdateService.updateConfiguration("second", FILE, searchBy("Title", "two")));

            assertEquals(List.of("one", "two"), fields());
        }

        @Test
        @DisplayName("replaces the entries of an earlier installation, also those that the file no longer has")
        void replacesOwnEntries() throws CockpitConfigurationException {
            backofficeConfigUpdateService.updateConfiguration("other", FILE, searchBy("Title", "other"));
            backofficeConfigUpdateService.updateConfiguration("first", FILE, searchBy("Title", "old", "Media", "gone"));
            backofficeConfigUpdateService.updateConfiguration("first", FILE, searchBy("Title", "new"));

            assertEquals(List.of("other", "new"), fields());
        }

        @Test
        @DisplayName("keeps the entries of the other files of the same extension")
        void keepsOtherFiles() throws CockpitConfigurationException {
            backofficeConfigUpdateService.updateConfiguration("first", FILE, searchBy("Title", "one"));
            backofficeConfigUpdateService.updateConfiguration("first", "more-backoffice-config.xml", searchBy("Title", "two"));

            assertEquals(List.of("one", "two"), fields());
        }

        @Test
        @DisplayName("replaces an entry that no extension has marked, as before")
        void replacesUnmarkedEntry() throws CockpitConfigurationException {
            backofficeConfigUpdateService.updateConfiguration(searchBy("Title", "unmarked"));
            backofficeConfigUpdateService.updateConfiguration("first", FILE, searchBy("Title", "one"));

            assertEquals(List.of("one"), fields());
        }

        @Test
        @DisplayName("the mark is still known after the configuration was stored, and has no value")
        void markSurvivesStoring() throws JAXBException, CockpitConfigurationException {
            backofficeConfigUpdateService.updateConfiguration("1. extension", FILE, searchBy("Title", "one"));
            final StringWriter writer = new StringWriter();
            createMarshaller().marshal(stored, writer);
            final Config loaded = backofficeConfigUpdateService.parseConfiguration(writer.toString());
            assertTrue(loaded.getContext().getFirst().getOtherAttributes().values().stream().allMatch(value -> value.toString().isEmpty()));

            backofficeConfigUpdateService.setCockpitConfigurationService(configurationService(loaded));
            backofficeConfigUpdateService.updateConfiguration("1. extension", FILE, searchBy("Title", "new"));

            assertEquals(List.of("new"), fields(loaded));
        }

        @Test
        @DisplayName("a reset gets the entries of all installed extensions again, also if one of the files can't be read")
        void addsInstalledAfterReset(@TempDir final Path directory) throws IOException {
            final BackofficeConfigurationFiles files = new BackofficeConfigurationFiles();
            files.put("first", List.of(Files.writeString(directory.resolve("first.xml"), searchBy("Title", "one"))));
            files.put("broken", List.of(Files.writeString(directory.resolve("broken.xml"), "<config"), directory.resolve("missing.xml")));
            files.put("second", List.of(Files.writeString(directory.resolve("second.xml"), searchBy("Title", "two"))));
            backofficeConfigUpdateService.setBackofficeConfigurationFiles(files);

            backofficeConfigUpdateService.addInstalledConfigurations();

            assertEquals(List.of("one", "two"), fields());
        }

        @Test
        @DisplayName("a start of the node adds lost entries, and keeps those that are there")
        void restoresOnlyLostEntries(@TempDir final Path directory) throws IOException, CockpitConfigurationException {
            final Path file = Files.writeString(directory.resolve(FILE), searchBy("Title", "of the file"));
            final BackofficeConfigurationUpdateEvent event = new BackofficeConfigurationUpdateEvent();
            event.setEventType(BackofficeConfigurationEventType.RESTORE);
            event.setEasyExtensionId("first");
            event.setEasyLocalEventId("event");
            event.setConfigurationPath(file.toString());
            @SuppressWarnings("unchecked") final GenericDao<EasyLocalEventModel> dao = mock(GenericDao.class);
            when(dao.find(anyMap())).thenReturn(List.of(mock(EasyLocalEventModel.class)));
            backofficeConfigUpdateService.setEasyLocalEventGenericDao(dao);
            backofficeConfigUpdateService.updateConfiguration("other", FILE, searchBy("Title", "other"));

            backofficeConfigUpdateService.listenEvent(event);
            assertEquals(List.of("other", "of the file"), fields());

            backofficeConfigUpdateService.updateConfiguration("first", FILE, searchBy("Title", "changed by hand"));
            backofficeConfigUpdateService.listenEvent(event);
            assertEquals(List.of("other", "changed by hand"), fields());
        }

        private List<String> fields() {
            return fields(stored);
        }

        private List<String> fields(final Config config) {
            return config.getContext().stream().flatMap(context -> namesOf(context).stream()).toList();
        }

        /** Pairs of a type and the name of the field to search in */
        private String searchBy(final String... typesAndFields) {
            final StringBuilder contexts = new StringBuilder();
            for (int i = 0; i < typesAndFields.length; i += 2) {
                contexts.append("""
                        <context type="%s" component="simple-search" merge-by="type" parent="GenericItem">
                          <s:simple-search xmlns:s="http://www.hybris.com/cockpitng/config/simplesearch"><s:field name="%s"/></s:simple-search>
                        </context>""".formatted(typesAndFields[i], typesAndFields[i + 1]));
            }
            return "<config xmlns=\"http://www.hybris.com/cockpit/config\">" + contexts + "</config>";
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Finds entries as the real service does: by their attributes that have a value */
    private static DefaultCockpitConfigurationService configurationService(final Config stored) throws CockpitConfigurationException {
        final DefaultCockpitConfigurationService service = mock(DefaultCockpitConfigurationService.class);
        when(service.loadRootConfiguration()).thenReturn(stored);
        when(service.getContext(any(Context.class))).thenAnswer(invocation -> attributes(invocation.getArgument(0)));
        when(service.findContext(any(Config.class), anyMap(), anyBoolean(), anyBoolean())).thenAnswer(invocation ->
                stored.getContext().stream().filter(context -> attributes(context).equals(invocation.getArgument(1))).toList());
        doAnswer(invocation -> {
            final Context context = invocation.getArgument(0);
            final Map<String, String> attributes = invocation.getArgument(1);
            context.setType(attributes.get("type"));
            context.setComponent(attributes.get("component"));
            return null;
        }).when(service).setContext(any(Context.class), anyMap());
        return service;
    }

    private static Map<String, String> attributes(final Context context) {
        final Map<String, String> attributes = new HashMap<>();
        for (Context current = context; current != null; current = current.getParentContext()) {
            if (current.getType() != null) {
                attributes.putIfAbsent("type", current.getType());
            }
            if (current.getComponent() != null) {
                attributes.putIfAbsent("component", current.getComponent());
            }
        }
        return attributes;
    }

    private static String getConfig() {
        return """
                <config xmlns="http://www.hybris.com/cockpit/config" xmlns:s="http://www.hybris.com/cockpitng/config/simplesearch"
                        xmlns:a="http://www.hybris.com/cockpitng/config/advancedsearch">
                  <context type="EasyRest">
                    <context component="simple-search" merge-by="type" parent="GenericItem">
                      <s:simple-search>
                        <s:field name="name"/>
                        <s:field name="springBean"/>
                        <s:field name="path"/>
                      </s:simple-search>
                    </context>
                    <context component="advanced-search" merge-by="type" parent="GenericItem">
                      <a:advanced-search>
                        <a:field-list>
                          <a:field name="name" selected="true"/>
                          <a:field name="springBean"/>
                        </a:field-list>
                      </a:advanced-search>
                    </context>
                  </context>
                </config>""";
    }

    private static Marshaller createMarshaller() throws JAXBException {
        return JAXBContext.newInstance(Config.class).createMarshaller();
    }

    /** The content of a context stays an XML element, each component of the Backoffice reads its own */
    private static List<Element> fieldsOf(final Context context) {
        final NodeList fields = assertInstanceOf(Element.class, context.getAny()).getElementsByTagNameNS("*", "field");
        return IntStream.range(0, fields.getLength()).mapToObj(fields::item).map(Element.class::cast).toList();
    }

    private static List<String> namesOf(final Context context) {
        return fieldsOf(context).stream().map(field -> field.getAttribute("name")).toList();
    }
}
