/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.listener.EasyExtensionEventListener;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyExtensionEventListenerTest {

    @InjectMocks
    private EasyExtensionEventListener eventListener;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Mock
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Mock
    private ClusterService clusterService;

    @Mock
    private ModelService modelService;

    @Mock
    private EasyEventLogger easyEventLogger;

    @Before
    public void setUp() throws Exception {
        eventListener = new EasyExtensionEventListener();
        openMocks(this).close();
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventLogger).logStart(anyString(), any());
        doNothing().when(easyEventLogger).logError(anyString(), any(), any());

    }

    @Test
    public void testOnEvent_ConfigUpdate_CurrentNode() throws EasyCoreException {
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn("000001").when(event).getEventId();
        doReturn(true).when(event).isLocalNodeOnly();

        EasyEventModel easyEvent = mock(EasyEventModel.class);
        doReturn(easyEvent).when(modelService).create(EasyEventModel.class);
        EasyLocalEventModel easyLocalEvent = mock(EasyLocalEventModel.class);
        doReturn("000001-0").when(easyLocalEvent).getCode();
        doReturn(easyLocalEvent).when(modelService).create(EasyLocalEventModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(easyEvent).getRepository();
        doReturn(List.of(easyEvent)).when(easyEventGenericDao).find(Map.of(EasyEventModel.CODE, "000001"));

        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(easyEvent).getType();
        doReturn("test").when(repository).getCode();
        doNothing().when(easyRepositoryService).updateRepository(repository, "000001-0", true);
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(repository, "000001-0", true);
    }

    @Test
    public void testOnEvent_ConfigUpdate_OtherNodes() throws EasyCoreException {
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn("000001").when(event).getEventId();
        doReturn(false).when(event).isLocalNodeOnly();

        EasyEventModel easyEvent = mock(EasyEventModel.class);
        doReturn(easyEvent).when(modelService).create(EasyEventModel.class);
        EasyLocalEventModel easyLocalEvent = mock(EasyLocalEventModel.class);
        doReturn("000001-0").when(easyLocalEvent).getCode();
        doReturn(easyLocalEvent).when(modelService).create(EasyLocalEventModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(easyEvent).getRepository();
        doReturn(List.of(easyEvent)).when(easyEventGenericDao).find(Map.of(EasyEventModel.CODE, "000001"));
        doNothing().when(easyRepositoryService).updateRepository(repository, "000001-0", false);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(easyEvent).getType();
        doReturn("test").when(repository).getCode();
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(repository, "000001-0", false);
    }

    @Test
    public void testOnEvent_ConfigUpdate_Exception() throws EasyCoreException {
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn("000001").when(event).getEventId();
        doReturn(false).when(event).isLocalNodeOnly();
        EasyEventModel easyEvent = mock(EasyEventModel.class);
        doReturn(easyEvent).when(modelService).create(EasyEventModel.class);
        EasyLocalEventModel easyLocalEvent = mock(EasyLocalEventModel.class);
        doReturn("000001-0").when(easyLocalEvent).getCode();
        doReturn(easyLocalEvent).when(modelService).create(EasyLocalEventModel.class);

        doReturn(easyEvent).when(modelService).create(EasyEventModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(List.of(easyEvent)).when(easyEventGenericDao).find(Map.of(EasyEventModel.CODE, "000001"));
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(easyEvent).getType();
        doReturn(repository).when(easyEvent).getRepository();
        doReturn("test").when(repository).getCode();
        doThrow(EasyCoreException.class).when(easyRepositoryService).updateRepository(repository, "000001-0", false);
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(repository, "000001-0", false);
    }

}