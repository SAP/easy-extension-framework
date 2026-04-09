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
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Marshaller;
import java.io.StringWriter;

import static org.junit.Assert.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class DefaultBackofficeConfigUpdateServiceUnitTest {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultBackofficeConfigUpdateServiceUnitTest.class);

    @InjectMocks
    private DefaultBackofficeConfigUpdateService backofficeConfigUpdateService;

    @Before
    public void setUp() throws Exception {
        backofficeConfigUpdateService = new DefaultBackofficeConfigUpdateService();
        openMocks(this).close();
    }

    @Test
    public void testParseXmlConfiguration() throws JAXBException {
        Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
        assertNotNull(config);
        assertTrue(config.getContext().getFirst().getContext().getFirst().getAny() instanceof SimpleSearch);
        assertTrue(config.getContext().getFirst().getContext().get(1).getAny() instanceof AdvancedSearch);
    }

    @Test
    public void testConvertConfigToXML() throws JAXBException {
        String configXml = getConfig();
        LOG.info("Converted config XML: {}", configXml);
        assertNotNull(configXml);
    }

    @Test
    public void testUpdateConfigurationFromXml() throws JAXBException, CockpitConfigurationException {
        String configXml = getConfig();
        assertTrue(backofficeConfigUpdateService.updateConfiguration(configXml));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testParseConfigurationThrowsOnEmptyString() {
        backofficeConfigUpdateService.parseConfiguration("");
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testParseConfigurationThrowsOnNullString() {
        backofficeConfigUpdateService.parseConfiguration(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseConfigurationThrowsOnInvalidXml() {
        backofficeConfigUpdateService.parseConfiguration("<not-valid-config/>");
    }

    @Test
    public void testParseConfigurationReturnsCorrectContextCount() throws JAXBException {
        // given
        Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
        // then
        assertNotNull(config);
        assertEquals(1, config.getContext().size());
        assertEquals(2, config.getContext().getFirst().getContext().size());
    }

    @Test
    public void testSimpleSearchFieldsAreParsedCorrectly() throws JAXBException {
        // given
        Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
        // when
        SimpleSearch simpleSearch = (SimpleSearch) config.getContext().getFirst().getContext().getFirst().getAny();
        // then
        assertEquals(3, simpleSearch.getField().size());
        assertEquals("Name", simpleSearch.getField().getFirst().getName());
        assertEquals("SpringBean", simpleSearch.getField().get(1).getName());
        assertEquals("Path", simpleSearch.getField().get(2).getName());
    }

    @Test
    public void testAdvancedSearchFieldsAreParsedCorrectly() throws JAXBException {
        // given
        Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
        // when
        AdvancedSearch advancedSearch = (AdvancedSearch) config.getContext().getFirst().getContext().get(1).getAny();
        // then
        assertEquals(2, advancedSearch.getFieldList().getField().size());
        assertEquals("Name", advancedSearch.getFieldList().getField().getFirst().getName());
        assertTrue(advancedSearch.getFieldList().getField().getFirst().isSelected());
    }

    private String getConfig() throws JAXBException {
        Config config = new Config();
        Context rootContext = new Context();
        config.getContext().add(rootContext);
        rootContext.setType("EasyRest");

        addSimpleSearch(rootContext);

        addAdvancedSearch(rootContext);

        Marshaller jaxbMarshaller = createMarshaller();

        jaxbMarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);

        StringWriter configurationStringWriter = new StringWriter();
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

    private void addAdvancedSearch(Context rootContext) {
        Context advancedSearchContext = new Context();
        rootContext.getContext().add(advancedSearchContext);
        advancedSearchContext.setComponent("advanced-search");
        advancedSearchContext.setMergeBy("type");
        advancedSearchContext.setParent("GenericItem");

        AdvancedSearch advancedSearch = new AdvancedSearch();
        advancedSearchContext.setAny(advancedSearch);
        FieldType nameField = new FieldType();
        nameField.setName("Name");
        nameField.setSelected(true);
        advancedSearch.setFieldList(new FieldListType());
        advancedSearch.getFieldList().getField().add(nameField);
        FieldType springBeanField = new FieldType();
        springBeanField.setName("SpringBean");
        advancedSearch.getFieldList().getField().add(springBeanField);
    }

    private void addSimpleSearch(Context rootContext) {
        Context simpleSearchContext = new Context();
        rootContext.getContext().add(simpleSearchContext);
        simpleSearchContext.setComponent("simple-search");
        simpleSearchContext.setMergeBy("type");
        simpleSearchContext.setParent("GenericItem");

        SimpleSearch simpleSearch = new SimpleSearch();
        simpleSearchContext.setAny(simpleSearch);
        Field name = new Field();
        name.setName("Name");
        simpleSearch.getField().add(name);
        Field springBean = new Field();
        springBean.setName("SpringBean");
        simpleSearch.getField().add(springBean);
        Field path = new Field();
        path.setName("Path");
        simpleSearch.getField().add(path);
    }
}
