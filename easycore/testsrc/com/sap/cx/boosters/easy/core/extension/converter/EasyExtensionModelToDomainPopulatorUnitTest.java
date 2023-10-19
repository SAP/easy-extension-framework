/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.converter;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.converters.Populator;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

/**
 * The type Easy extension model to entity converter unit test.
 */
@UnitTest
public class EasyExtensionModelToDomainPopulatorUnitTest {

    @InjectMocks
    private Populator<EasyExtensionModel, EasyExtension> easyExtensionModelToDomainPopulator;

    @Mock
    private EasyEventService easyEventService;

    private EasyExtensionModel model;

    /**
     * Sets up.
     */
    @Before
    public void setUp() throws Exception {
        easyExtensionModelToDomainPopulator = new EasyExtensionModelToDomainPopulator();
        openMocks(this).close();
        model = mock(EasyExtensionModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn("testExtension").when(model).getId();
        doReturn("Test Extension").when(model).getName();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "4dg89hd", ExtensionVersionType.INSTALLED, "353kj6")).when(model).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.1", ExtensionVersionType.INSTALLED, "0.0.1")).when(model).getVersion();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "0.1", ExtensionVersionType.AVAILABLE, "0.2")).when(model).getEasyVersion();
        doReturn("Test Extension Description").when(model).getDescription();
        doReturn("Init.groovy").when(model).getInit();
        doReturn("testIconPath").when(model).getIcon();
        doReturn("src/main/groovy").when(model).getGroovyMainPath();
        doReturn("src/test/groovy").when(model).getGroovyTestPath();
        doReturn(repository).when(model).getRepository();
        doReturn("test-repository").when(repository).getCode();

    }

    /**
     * Test convert.
     */
    @Test
    public void testPopulateNoLatestEvent() {
        EasyExtension extension = EasyExtension.instance();
        doReturn(null).when(easyEventService).getLatestEvent(anyString(), anyString());
        easyExtensionModelToDomainPopulator.populate(model, extension);
        assertNotNull(extension);
        assertEquals(model.getId(), extension.getId());
        assertEquals(model.getName(), extension.getName());
        assertEquals(model.getVersion().get(ExtensionVersionType.AVAILABLE), getValue(extension.getVersion(), EasyCoreConstants.AVAILABLE));
        assertEquals(model.getVersion().get(ExtensionVersionType.INSTALLED), getValue(extension.getVersion(), EasyCoreConstants.INSTALLED));
        assertEquals(model.getDescription(), extension.getDescription());
        assertEquals(model.getInit(), extension.getInit());
        assertEquals(model.getIcon(), extension.getThumbnail());
        assertEquals(model.getGroovyMainPath(), extension.getGroovyMainPath());
        assertEquals(model.getGroovyTestPath(), extension.getGroovyTestPath());
    }

    /**
     * Test convert.
     */
    @Test
    public void testPopulateWithLatestEvent() {
        EasyExtension extension = EasyExtension.instance();
        EasyEventModel latestEvent = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(latestEvent).getStatus();
        doReturn(latestEvent).when(easyEventService).getLatestEvent(anyString(), anyString());
        doReturn(100).when(easyEventService).getCompletionProgress(latestEvent);
        easyExtensionModelToDomainPopulator.populate(model, extension);
        assertNotNull(extension);
        assertEquals(model.getId(), extension.getId());
        assertEquals(model.getName(), extension.getName());
        assertEquals(model.getVersion().get(ExtensionVersionType.AVAILABLE), getValue(extension.getVersion(), EasyCoreConstants.AVAILABLE));
        assertEquals(model.getVersion().get(ExtensionVersionType.INSTALLED), getValue(extension.getVersion(), EasyCoreConstants.INSTALLED));
        assertEquals(model.getDescription(), extension.getDescription());
        assertEquals(model.getInit(), extension.getInit());
        assertEquals(model.getIcon(), extension.getThumbnail());
        assertEquals(model.getGroovyMainPath(), extension.getGroovyMainPath());
        assertEquals(model.getGroovyTestPath(), extension.getGroovyTestPath());
    }

    private String getValue(Object object, String key) {
        if (object == null) {
            return null;
        } else if (object instanceof String value) {
            return value;
        } else if (object instanceof Map<?, ?> map && map.containsKey(key)) {
            return map.get(key).toString();
        } else {
            return null;
        }
    }
}
