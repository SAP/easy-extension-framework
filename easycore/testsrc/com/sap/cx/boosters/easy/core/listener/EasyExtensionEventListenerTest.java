/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.listener.EasyExtensionEventListener;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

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


    @Before
    public void setUp() throws Exception {
        eventListener = new EasyExtensionEventListener();
        openMocks(this).close();
    }

    @Test
    public void testOnEvent_ConfigUpdate_CurrentNode() throws EasyCoreException {
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn("000001").when(event).getEventId();
        doReturn(true).when(event).isLocalNodeOnly();

        EasyEventModel easyEvent = mock(EasyEventModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(easyEvent).getRepository();
        doReturn(easyEvent).when(easyEventGenericDao).find(Map.of(EasyEventModel.CODE, "000001"));

        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(easyEvent).getType();
        doReturn("test").when(repository).getCode();
        doNothing().when(easyRepositoryService).updateRepository(any(EasyRepositoryModel.class), anyString(), anyBoolean());
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(repository, "000001", true);
    }

    @Test
    public void testOnEvent_ConfigUpdate_OtherNodes() throws EasyCoreException {
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn("000001").when(event).getEventId();
        doReturn(false).when(event).isLocalNodeOnly();

        EasyEventModel easyEvent = mock(EasyEventModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(easyEvent).getRepository();
        doReturn(easyEvent).when(easyEventGenericDao).find(Map.of(EasyEventModel.CODE, event.getEventId()));

        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(easyEvent).getType();
        doReturn("test").when(repository).getCode();
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(repository, event.getEventId(), false);
    }

    @Test
    public void testOnEvent_ConfigUpdate_Exception() throws EasyCoreException {
        EasyExtensionEvent event = mock(EasyExtensionEvent.class);
        doReturn("000001").when(event).getEventId();
        doReturn(false).when(event).isLocalNodeOnly();
        EasyEventModel easyEvent = mock(EasyEventModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(easyEvent).when(easyEventGenericDao).find(Map.of(EasyEventModel.CODE, event.getEventId()));
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(easyEvent).getType();
        doReturn(repository).when(easyEvent).getRepository();
        doReturn("test").when(repository).getCode();
        doThrow(EasyCoreException.class).when(easyRepositoryService).updateRepository(repository, event.getEventId(), true);
        eventListener.onApplicationEvent(event);
        verify(easyRepositoryService, atLeastOnce()).updateRepository(repository, event.getEventId(), true);
    }

}