/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.Map;

import static org.mockito.Matchers.any;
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
public class EasyExtRedeployListenerTest {

    private static final String CLUSTER_ID = "cluster.id";

    @InjectMocks
    private EasyExtRedeployListener easyExtRedeployListener;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private EasyExtensionService easyExtensionService;

    @Mock
    private EasyExtensionInstaller easyExtensionInstaller;

    @Mock
    private UserService userService;

    @Mock
    private GenericDao<EasyRepositoryModel> repositoryDao;

    @Mock
    private Configuration configuration;


    @Before
    public void setUp() {
        easyExtRedeployListener = new EasyExtRedeployListener();
        MockitoAnnotations.initMocks(this);
        when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    @Test
    public void testOnEvent_ConfigUpdateSameNode() throws EasyCoreException {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.CONFIG_UPDATE).when(event).getEventType();
        doReturn("test").when(event).getRepoCode();
        when(configuration.getString(CLUSTER_ID)).thenReturn("0");
        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, never()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionService, never()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate_NoRepositoryFound() throws EasyCoreException {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.CONFIG_UPDATE).when(event).getEventType();
        doReturn("test").when(event).getRepoCode();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);

        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.emptyList());

        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionService, never()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate_Exception() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.CONFIG_UPDATE).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);

        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));

        doThrow(new EasyCoreException("Test exception")).when(easyExtensionService).updateRepository(anyString());
        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionService, atLeastOnce()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_ConfigUpdate() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.CONFIG_UPDATE).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);

        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        doNothing().when(easyExtensionService).updateRepository(anyString());
        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionService, atLeastOnce()).updateRepository(event.getRepoCode());
    }

    @Test
    public void testOnEvent_RedeployRepository_SameNode() throws EasyCoreException {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_REPOSITORY).when(event).getEventType();
        doReturn("test").when(event).getRepoCode();
        doReturn("user").when(event).getEventOwner();

        when(configuration.getString(CLUSTER_ID)).thenReturn(
                "0");
        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, never()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionService, never()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId(), event.getEventOwner());
    }

    @Test
    public void testOnEvent_RedeployRepository_NoRepositoryFound() throws EasyCoreException {

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_REPOSITORY).when(event).getEventType();
        doReturn("test").when(event).getRepoCode();
        doReturn("user").when(event).getEventOwner();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);

        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.emptyList());

        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionService, never()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId(), event.getEventOwner());
    }

    @Test
    public void testOnEvent_RedeployRepository_NoUserInEvent() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_REPOSITORY).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);
        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(userService, never()).getUserForUID(any());
        verify(easyExtensionService, atLeastOnce()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId(), event.getEventOwner());
    }

    @Test
    public void testOnEvent_RedeployRepository_Exception() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_REPOSITORY).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();
        doReturn("user").when(event).getEventOwner();
        doReturn("globalId").when(event).getGlobalDeploymentId();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);
        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        UserModel mockUser = mock(UserModel.class);
        when(userService.getUserForUID("user")).thenReturn(mockUser);
        doThrow(new EasyCoreException("Test exception")).when(easyExtensionService).reloadEasyExtensions(anyString(),
                anyString(), anyString());

        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(userService, atLeastOnce()).setCurrentUser(mockUser);
        verify(easyExtensionService, atLeastOnce()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId(), event.getEventOwner());
    }

    @Test
    public void testOnEvent_RedeployRepository() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_REPOSITORY).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();
        doReturn("user").when(event).getEventOwner();
        doReturn("globalId").when(event).getGlobalDeploymentId();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);
        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        UserModel mockUser = mock(UserModel.class);
        when(userService.getUserForUID("user")).thenReturn(mockUser);

        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(userService, atLeastOnce()).setCurrentUser(mockUser);
        verify(easyExtensionService, atLeastOnce()).reloadEasyExtensions(event.getRepoCode(),
                event.getGlobalDeploymentId(), event.getEventOwner());
    }

    @Test
    public void testOnEvent_RedeployExtension_SameNode() throws EasyCoreException {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_EXTENSION).when(event).getEventType();
        doReturn("test").when(event).getRepoCode();
        doReturn("extId").when(event).getExtensionId();
        doReturn("user").when(event).getEventOwner();

        when(configuration.getString(CLUSTER_ID)).thenReturn(
                "0");
        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, never()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionInstaller, never()).loadEasyExtension(event.getRepoCode(),
                event.getGlobalDeploymentId(), getReloadParameters());
    }

    private EasyExtensionActionParameters getReloadParameters() {
        return EasyExtensionActionParameters.instance().withInitImpexEnabled(true).withInitScriptEnabled(true)
                .withInitPropertiesEnabled(true).withLoadBeansEnabled(true);
    }

    @Test
    public void testOnEvent_RedeployExtension_NoRepositoryFound() throws EasyCoreException {

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_EXTENSION).when(event).getEventType();
        doReturn("test").when(event).getRepoCode();
        doReturn("extId").when(event).getExtensionId();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);

        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.emptyList());

        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(easyExtensionInstaller, never()).loadEasyExtension(event.getRepoCode(),
                event.getGlobalDeploymentId(), getReloadParameters());
    }

    @Test
    public void testOnEvent_RedeployExtension_NoUserInEvent() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_EXTENSION).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();
        doReturn("extId").when(event).getExtensionId();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);
        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(userService, never()).getUserForUID(any());
        verify(easyExtensionInstaller, atLeastOnce()).loadEasyExtension(event.getRepoCode(),
                event.getExtensionId(), getReloadParameters());
    }

    @Test
    public void testOnEvent_RedeployExtension_Exception() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_EXTENSION).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();
        doReturn("user").when(event).getEventOwner();
        doReturn("globalId").when(event).getGlobalDeploymentId();
        doReturn("extId").when(event).getExtensionId();

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);
        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        UserModel mockUser = mock(UserModel.class);
        when(userService.getUserForUID("user")).thenReturn(mockUser);
        doThrow(new EasyCoreException("Test exception")).when(easyExtensionInstaller).loadEasyExtension(anyString(),
                anyString(), any());

        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(userService, atLeastOnce()).setCurrentUser(mockUser);
        verify(easyExtensionInstaller, atLeastOnce()).loadEasyExtension(event.getRepoCode(),
                event.getExtensionId(), getReloadParameters());
    }

    @Test
    public void testOnEvent_RedeployExtension() throws EasyCoreException {
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("test");

        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        doReturn("0").when(event).getClusterId();
        doReturn(UpdateEventType.REDEPLOY_EXTENSION).when(event).getEventType();
        doReturn(repository.getCode()).when(event).getRepoCode();
        doReturn("user").when(event).getEventOwner();
        doReturn("globalId").when(event).getGlobalDeploymentId();
        doReturn("extId").when(event).getExtensionId();
        doNothing().when(easyExtensionInstaller).loadEasyExtension(anyString(), anyString(), any());

        when(configuration.getProperty(CLUSTER_ID)).thenReturn(1);
        when(repositoryDao.find(Map.of(EasyRepositoryModel.CODE, event.getRepoCode()))).thenReturn(Collections.singletonList(repository));
        UserModel mockUser = mock(UserModel.class);
        when(userService.getUserForUID("user")).thenReturn(mockUser);

        easyExtRedeployListener.onEvent(event);
        verify(repositoryDao, atLeastOnce()).find(Map.of(EasyRepositoryModel.CODE,
                event.getRepoCode()));
        verify(userService, atLeastOnce()).setCurrentUser(mockUser);
        verify(easyExtensionInstaller, atLeastOnce()).loadEasyExtension(event.getRepoCode(),
                event.getExtensionId(), getReloadParameters());
    }
}