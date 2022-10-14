/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.configuration.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.junit.Before;
import org.junit.Test;

import static org.mockito.Matchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
public class EasyExtRedeployListenerTest {

    private static final String EASY_EXTENSIONS_REPO_BRANCH = "easy.extensions_repo.branch";

    private static final String EASY_EXTENSIONS_REPO_URL = "easy.extensions_repo.url";

    private static final String CLUSTER_ID = "cluster.id";

    private EasyExtRedeployListener easyExtRedeployListener;

    @Before
    public void setUp() {
        ConfigurationService configurationService = mock(ConfigurationService.class);
        EasyExtensionService easyExtensionService = mock(EasyExtensionService.class);
        UserService userService = mock(UserService.class);
        easyExtRedeployListener = new EasyExtRedeployListener(configurationService, easyExtensionService, userService);
        Configuration configuration = mock(Configuration.class);
        when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    @Test
    public void testOnEvent_NoUserInEvent() {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        when(event.getClusterId()).thenReturn("0");
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getUserService(), never()).setCurrentUser(any());
    }

    @Test
    public void testOnEvent_UserExistsInEvent() {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        when(event.getEventOwner()).thenReturn("user");
        UserModel user = mock(UserModel.class);
        when(easyExtRedeployListener.getUserService().getUserForUID(event.getEventOwner())).thenReturn(user);
        when(event.getClusterId()).thenReturn("0");
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getUserService(), atLeastOnce()).setCurrentUser(user);
    }

    @Test
    public void testOnEvent_ConfigUpdateSameNode() {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        when(event.getEventType()).thenReturn(UpdateEventType.CONFIG_UPDATE);
        when(event.getClusterId()).thenReturn("0");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(0);
        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EASY_EXTENSIONS_REPO_BRANCH, event.getRepoBranch());
    }

    @Test
    public void testOnEvent_ConfigUpdateWithCredentials() {
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
        event.setEventOwner("user");
        event.setRepoURL("some_url");
        event.setRepoBranch("main");
        event.setUserId("user");
        event.setPassword("password");
        event.setEventType(UpdateEventType.CONFIG_UPDATE);
        event.setGlobalDeploymentId("000000");
        UserModel user = mock(UserModel.class);
        when(easyExtRedeployListener.getUserService().getUserForUID(event.getEventOwner())).thenReturn(user);
        event.setClusterId("0");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EASY_EXTENSIONS_REPO_BRANCH, event.getRepoBranch());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EASY_EXTENSIONS_REPO_URL, event.getRepoURL());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, event.getUserId());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, event.getPassword());
    }

    @Test
    public void testOnEvent_ConfigUpdateWithNoBranch() {
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
        event.setEventOwner("user");
        event.setRepoURL("some_url");
        event.setUserId("user");
        event.setPassword("password");
        event.setEventType(UpdateEventType.CONFIG_UPDATE);
        event.setGlobalDeploymentId("000000");
        UserModel user = mock(UserModel.class);
        when(easyExtRedeployListener.getUserService().getUserForUID(event.getEventOwner())).thenReturn(user);
        event.setClusterId("0");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EASY_EXTENSIONS_REPO_BRANCH, event.getRepoBranch());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EASY_EXTENSIONS_REPO_URL, event.getRepoURL());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, event.getUserId());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, event.getPassword());
    }

    @Test
    public void testOnEvent_ConfigUpdateWithNoRepoUrl() {
        EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
        event.setEventOwner("user");
        event.setUserId("user");
        event.setPassword("password");
        event.setEventType(UpdateEventType.CONFIG_UPDATE);
        event.setGlobalDeploymentId("000000");
        UserModel user = mock(UserModel.class);
        when(easyExtRedeployListener.getUserService().getUserForUID(event.getEventOwner())).thenReturn(user);
        event.setClusterId("0");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EASY_EXTENSIONS_REPO_BRANCH, event.getRepoBranch());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EASY_EXTENSIONS_REPO_URL, event.getRepoURL());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, event.getUserId());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), never()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, event.getPassword());
    }

    @Test
    public void testOnEvent_ConfigUpdateWithNoCredentials() {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        when(event.getEventOwner()).thenReturn("user");
        when(event.getRepoURL()).thenReturn("some_url");
        when(event.getRepoBranch()).thenReturn("main");
        when(event.getEventType()).thenReturn(UpdateEventType.CONFIG_UPDATE);
        when(event.getGlobalDeploymentId()).thenReturn("000000");
        UserModel user = mock(UserModel.class);
        when(easyExtRedeployListener.getUserService().getUserForUID(event.getEventOwner())).thenReturn(user);
        when(event.getClusterId()).thenReturn("0");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EASY_EXTENSIONS_REPO_BRANCH, event.getRepoBranch());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EASY_EXTENSIONS_REPO_URL, event.getRepoURL());
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, StringUtils.EMPTY);
        verify(easyExtRedeployListener.getConfigurationService().getConfiguration(), atLeastOnce()).setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, StringUtils.EMPTY);
    }

    @Test
    public void testOnEvent_Redeploy() throws EasyCoreException {
        EasyExtensionUpdateEvent event = mock(EasyExtensionUpdateEvent.class);
        when(event.getPassword()).thenReturn("password");
        when(event.getEventType()).thenReturn(UpdateEventType.REDEPLOYEXTENSIONS);
        when(event.getGlobalDeploymentId()).thenReturn("000000");
        when(event.getClusterId()).thenReturn("0");
        when(easyExtRedeployListener.getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)).thenReturn(1);

        easyExtRedeployListener.onEvent(event);
        verify(easyExtRedeployListener.getEasyExtensionService(), atLeastOnce()).reloadEasyExtensions(event.getPassword(), event.getGlobalDeploymentId());
    }
}