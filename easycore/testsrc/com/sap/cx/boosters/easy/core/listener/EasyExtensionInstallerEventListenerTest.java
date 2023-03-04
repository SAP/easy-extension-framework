/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.listener.EasyExtensionInstallerEventListener;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.Map;

import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
public class EasyExtensionInstallerEventListenerTest {

    @InjectMocks
    private EasyExtensionInstallerEventListener eventListener;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Mock
    private Configuration configuration;

    @Mock
    private ClusterService clusterService;


    @Before
    public void setUp() {
        eventListener = new EasyExtensionInstallerEventListener();
        MockitoAnnotations.initMocks(this);
        when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    @Test
    public void testOnEvent_ConfigUpdateSameNode() throws EasyCoreException {
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(0).when(clusterService).getClusterId();
        doReturn(0).when(event).getClusterId();
        doReturn(EasyEventType.UPDATE_REPOSITORY).when(event).getEventType();
        doReturn("test").when(event).getRepoCode();
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, never()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate_Exception() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(1).when(clusterService).getClusterId();
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn(0).when(event).getClusterId();
        doReturn(EasyEventType.UPDATE_REPOSITORY).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();

        doThrow(new EasyCoreException("Test exception")).when(easyRepositoryService).updateRepository(anyString());
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(1).when(clusterService).getClusterId();
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn(0).when(event).getClusterId();
        doReturn(EasyEventType.UPDATE_REPOSITORY).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();

        doNothing().when(easyRepositoryService).updateRepository(anyString());
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(event.getRepoCode());
    }

}