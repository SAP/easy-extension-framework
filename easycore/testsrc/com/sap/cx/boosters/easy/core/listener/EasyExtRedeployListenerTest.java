/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
public class EasyExtRedeployListenerTest {

    private static final String CLUSTER_ID = "cluster.id";

    private EasyExtRedeployListener easyExtRedeployListener;

    @Before
    public void setUp() {
        ConfigurationService configurationService = mock(ConfigurationService.class);
        EasyExtensionService easyExtensionService = mock(EasyExtensionService.class);
        UserService userService = mock(UserService.class);
        GenericDao<RepositoryModel> repositoryDao = (GenericDao<RepositoryModel>) mock(DefaultGenericDao.class);
        easyExtRedeployListener = new EasyExtRedeployListener(configurationService, easyExtensionService,
                repositoryDao, userService);
        Configuration configuration = mock(Configuration.class);
        when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    @Test
    public void testOnEvent_ConfigUpdateSameNode() throws EasyCoreException {
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.CONFIG_UPDATE, "test");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getString(CLUSTER_ID)).thenReturn(
                "0");
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), never()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getEasyExtensionService(), never()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate_NoRepositoryFound() throws EasyCoreException {
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.CONFIG_UPDATE, "test");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        when(easyExtRedeployListener.getRepositoryDao().find(Map.of(RepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.emptyList());

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), atLeastOnce()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getEasyExtensionService(), never()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate_Exception() throws EasyCoreException {
        RepositoryModel repository = mock(RepositoryModel.class);
        when(repository.getCode()).thenReturn("test");
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.CONFIG_UPDATE, repository.getCode());
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        when(easyExtRedeployListener.getRepositoryDao().find(Map.of(RepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));

        doThrow(new EasyCoreException("Test exception")).when(easyExtRedeployListener.getEasyExtensionService()).updateRepository(anyString());
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), atLeastOnce()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getEasyExtensionService(), atLeastOnce()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate() throws EasyCoreException {
        RepositoryModel repository = mock(RepositoryModel.class);
        when(repository.getCode()).thenReturn("test");
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.CONFIG_UPDATE, repository.getCode());
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        when(easyExtRedeployListener.getRepositoryDao().find(Map.of(RepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        doNothing().when(easyExtRedeployListener.getEasyExtensionService()).updateRepository(anyString());
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), atLeastOnce()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getEasyExtensionService(), atLeastOnce()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_Redeploy_SameNode() throws EasyCoreException {
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.REDEPLOYEXTENSIONS, "test");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getString(CLUSTER_ID)).thenReturn(
                "0");
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), never()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getEasyExtensionService(), never()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId());
    }

    @Test
    public void testOnEvent_Redeploy_NoRepositoryFound() throws EasyCoreException {
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.REDEPLOYEXTENSIONS, "test");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        when(easyExtRedeployListener.getRepositoryDao().find(Map.of(RepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.emptyList());

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), atLeastOnce()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getEasyExtensionService(), never()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId());
    }

    @Test
    public void testOnEvent_Redeploy_NoUserInEvent() throws EasyCoreException {
        RepositoryModel repository = mock(RepositoryModel.class);
        when(repository.getCode()).thenReturn("test");
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.REDEPLOYEXTENSIONS, repository.getCode());
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);
        when(easyExtRedeployListener.getRepositoryDao().find(Map.of(RepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), atLeastOnce()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getUserService(), never()).getUserForUID(any());
        verify(easyExtRedeployListener.getEasyExtensionService(), atLeastOnce()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId());
    }

    @Test
    public void testOnEvent_Redeploy_Exception() throws EasyCoreException {
        RepositoryModel repository = mock(RepositoryModel.class);
        when(repository.getCode()).thenReturn("test");
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.REDEPLOYEXTENSIONS,
                repository.getCode(), "user", "globalId");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);
        when(easyExtRedeployListener.getRepositoryDao().find(Map.of(RepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        UserModel mockUser = mock(UserModel.class);
        when(easyExtRedeployListener.getUserService().getUserForUID("user")).thenReturn(mockUser);
        doThrow(new EasyCoreException("Test exception")).when(easyExtRedeployListener.getEasyExtensionService()).updateRepository(anyString());

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), atLeastOnce()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getUserService(), atLeastOnce()).setCurrentUser(mockUser);
        verify(easyExtRedeployListener.getEasyExtensionService(), atLeastOnce()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId());
    }

    @Test
    public void testOnEvent_Redeploy() throws EasyCoreException {
        RepositoryModel repository = mock(RepositoryModel.class);
        when(repository.getCode()).thenReturn("test");
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent("0", UpdateEventType.REDEPLOYEXTENSIONS,
                repository.getCode(), "user", "globalId");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);
        when(easyExtRedeployListener.getRepositoryDao().find(Map.of(RepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        UserModel mockUser = mock(UserModel.class);
        when(easyExtRedeployListener.getUserService().getUserForUID("user")).thenReturn(mockUser);

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getRepositoryDao(), atLeastOnce()).find(Map.of(RepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtRedeployListener.getUserService(), atLeastOnce()).setCurrentUser(mockUser);
        verify(easyExtRedeployListener.getEasyExtensionService(), atLeastOnce()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId());
    }
}