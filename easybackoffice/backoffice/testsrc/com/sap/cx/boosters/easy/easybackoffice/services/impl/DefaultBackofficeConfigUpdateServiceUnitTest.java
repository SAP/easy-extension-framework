/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.services.impl;

import com.hybris.cockpitng.core.config.CockpitConfigurationException;
import com.hybris.cockpitng.core.config.impl.jaxb.Config;
import com.hybris.cockpitng.core.config.impl.jaxb.Context;
import com.hybris.cockpitng.core.config.impl.jaxb.hybris.advancedsearch.AdvancedSearch;
import com.hybris.cockpitng.core.config.impl.jaxb.hybris.advancedsearch.FieldListType;
import com.hybris.cockpitng.core.config.impl.jaxb.hybris.advancedsearch.FieldType;
import com.hybris.cockpitng.core.config.impl.jaxb.hybris.simplesearch.Field;
import com.hybris.cockpitng.core.config.impl.jaxb.hybris.simplesearch.SimpleSearch;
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

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;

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
        @DisplayName("first child context should deserialise to SimpleSearch")
        void testFirstContextIsSimpleSearch() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
            assertInstanceOf(SimpleSearch.class, config.getContext().getFirst().getContext().getFirst().getAny());
        }

        @Test
        @DisplayName("second child context should deserialise to AdvancedSearch")
        void testSecondContextIsAdvancedSearch() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
            assertInstanceOf(AdvancedSearch.class, config.getContext().getFirst().getContext().get(1).getAny());
        }

        @Test
        @DisplayName("SimpleSearch should contain exactly 3 fields with correct names")
        void testSimpleSearchFieldsAreParsedCorrectly() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
            final SimpleSearch simpleSearch = (SimpleSearch) config.getContext().getFirst().getContext().getFirst().getAny();

            assertEquals(3, simpleSearch.getField().size());
            assertEquals("name",       simpleSearch.getField().getFirst().getName());
            assertEquals("springBean", simpleSearch.getField().get(1).getName());
            assertEquals("path",       simpleSearch.getField().get(2).getName());
        }

        @Test
        @DisplayName("AdvancedSearch should contain exactly 2 fields; first field should be 'Name' and selected=true")
        void testAdvancedSearchFieldsAreParsedCorrectly() throws JAXBException {
            final Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
            final AdvancedSearch advancedSearch = (AdvancedSearch) config.getContext().getFirst().getContext().get(1).getAny();

            assertEquals(2, advancedSearch.getFieldList().getField().size());
            assertEquals("name", advancedSearch.getFieldList().getField().getFirst().getName());
            assertTrue(advancedSearch.getFieldList().getField().getFirst().isSelected());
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
    @DisplayName("updateConfiguration(xml) should return true for valid Config XML")
    void testUpdateConfigurationFromXml() throws JAXBException, CockpitConfigurationException {
        final String configXml = getConfig();
        LOG.info("Converted config XML: {}", configXml);
        assertTrue(backofficeConfigUpdateService.updateConfiguration(configXml));
    }

    @Test
    @DisplayName("getConfig() helper should produce a non-null XML string")
    void testConvertConfigToXML() throws JAXBException {
        final String configXml = getConfig();
        assertNotNull(configXml);
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private String getConfig() throws JAXBException {
        final Config config = new Config();
        final Context rootContext = new Context();
        config.getContext().add(rootContext);
        rootContext.setType("EasyRest");

        addSimpleSearch(rootContext);
        addAdvancedSearch(rootContext);

        final Marshaller jaxbMarshaller = createMarshaller();
        jaxbMarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);

        final StringWriter configurationStringWriter = new StringWriter();
        jaxbMarshaller.marshal(config, configurationStringWriter);
        return configurationStringWriter.toString();
    }

    private Marshaller createMarshaller() throws JAXBException {
        final Marshaller marshaller = getJAXBContext().createMarshaller();
        marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
        return marshaller;
    }

    private JAXBContext getJAXBContext() throws JAXBException {
        return JAXBContext.newInstance(Config.class);
    }

    private void addAdvancedSearch(final Context rootContext) {
        final Context advancedSearchContext = new Context();
        rootContext.getContext().add(advancedSearchContext);
        advancedSearchContext.setComponent("advanced-search");
        advancedSearchContext.setMergeBy("type");
        advancedSearchContext.setParent("GenericItem");

        final AdvancedSearch advancedSearch = new AdvancedSearch();
        advancedSearchContext.setAny(advancedSearch);
        final FieldType nameField = new FieldType();
        nameField.setName("name");
        nameField.setSelected(true);
        advancedSearch.setFieldList(new FieldListType());
        advancedSearch.getFieldList().getField().add(nameField);
        final FieldType springBeanField = new FieldType();
        springBeanField.setName("springBean");
        advancedSearch.getFieldList().getField().add(springBeanField);
    }

    private void addSimpleSearch(final Context rootContext) {
        final Context simpleSearchContext = new Context();
        rootContext.getContext().add(simpleSearchContext);
        simpleSearchContext.setComponent("simple-search");
        simpleSearchContext.setMergeBy("type");
        simpleSearchContext.setParent("GenericItem");

        final SimpleSearch simpleSearch = new SimpleSearch();
        simpleSearchContext.setAny(simpleSearch);
        final Field name = new Field();
        name.setName("name");
        simpleSearch.getField().add(name);
        final Field springBean = new Field();
        springBean.setName("springBean");
        simpleSearch.getField().add(springBean);
        final Field path = new Field();
        path.setName("path");
        simpleSearch.getField().add(path);
    }
}
