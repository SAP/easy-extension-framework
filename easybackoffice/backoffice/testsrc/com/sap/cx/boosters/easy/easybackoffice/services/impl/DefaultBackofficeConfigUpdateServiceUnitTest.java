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
import com.sap.cx.boosters.easy.easybackoffice.services.BackofficeConfigUpdateService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.MockitoAnnotations;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Marshaller;
import java.io.StringWriter;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@UnitTest
public class DefaultBackofficeConfigUpdateServiceUnitTest {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultBackofficeConfigUpdateServiceUnitTest.class);

    @InjectMocks
    private DefaultBackofficeConfigUpdateService backofficeConfigUpdateService;

    @Before
    public void setUp() {
        backofficeConfigUpdateService = new DefaultBackofficeConfigUpdateService();
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void testParseXmlConfiguration() throws JAXBException {
        Config config = backofficeConfigUpdateService.parseConfiguration(getConfig());
        assertNotNull(config);
        assertTrue(config.getContext().get(0).getContext().get(0).getAny() instanceof SimpleSearch);
        assertTrue(config.getContext().get(0).getContext().get(1).getAny() instanceof AdvancedSearch);
    }

    @Test
    public void testConvertConfigToXML() throws JAXBException {
        String configXml = getConfig();
        LOG.info("Converted config JSON: {}", configXml);
        assertNotNull(configXml);
    }

    @Test
    public void testUpdateConfigurationFromXml() throws JAXBException, CockpitConfigurationException {
        String configXml = getConfig();
        assertTrue(backofficeConfigUpdateService.updateConfiguration(configXml));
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