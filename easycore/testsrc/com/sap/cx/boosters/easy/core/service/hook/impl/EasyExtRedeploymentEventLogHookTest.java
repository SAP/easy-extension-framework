/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook.impl;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtRedeploymentHook;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.tx.Transaction;
import de.hybris.platform.util.Config;
import de.hybris.platform.core.PK;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Calendar;
import java.util.List;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH;
import static org.junit.Assert.*;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.initMocks;

@UnitTest
public class EasyExtRedeploymentEventLogHookTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtRedeploymentEventLogHookTest.class);

    @InjectMocks
    private EasyExtRedeploymentEventLogHook easyExtRedeploymentEventLogHook;

    @Mock
    private ClusterService clusterService;

    @Mock
    private UserService userService;

    @Mock
    private ModelService modelService;

    @Mock
    private EasyGitService easyGitService;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    @Mock
    private FlexibleSearchService flexibleSearchService;

    @Before
    public void setUp() {
        easyExtRedeploymentEventLogHook = new EasyExtRedeploymentEventLogHook();
        initMocks(this);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getString(CONFIG_EASY_REPOSITORY_BRANCH)).thenReturn("main");
        when(easyGitService.getEasyExtensionsDir()).thenReturn("demo");
        when(easyGitService.getCommitId(easyGitService.getEasyExtensionsDir())).thenReturn("h87y8b87g8");
    }

    @Test
    public void testServerStartupLoggingDisabled() {
        easyExtRedeploymentEventLogHook.setLogStartupEasyEvents(false);
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(true);
        easyExtRedeploymentEventLogHook.beforeDeploy("globalId", "localId");
        verify(modelService, never()).create(EasyEventLogModel.class);
    }

    @Test
    public void testServerStartupLoggingEnabled() {
        easyExtRedeploymentEventLogHook.setLogStartupEasyEvents(true);
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(currentUser.getUid()).thenReturn("anonymous");
        when(userService.isAnonymousUser(currentUser)).thenReturn(true);
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getUser()).thenReturn(currentUser);
        when(modelService.create(EasyEventLogModel.class)).thenReturn(eventLog);
        when(flexibleSearchService.getModelByExample(eventLog)).thenThrow(mock(ModelNotFoundException.class));
        easyExtRedeploymentEventLogHook.beforeDeploy("globalId", "localId");
        verify(modelService, atLeastOnce()).save(eventLog);
    }

    @Test
    public void testEasyLoggingDisabled() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(false);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(false);
        easyExtRedeploymentEventLogHook.beforeDeploy("globalId", "localId");
        verify(modelService, never()).create(EasyEventLogModel.class);
    }

    @Test
    public void testEasyLoggingDisabled_AnonymousUser() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(false);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(true);
        easyExtRedeploymentEventLogHook.beforeDeploy("globalId", "localId");
        verify(modelService, never()).create(EasyEventLogModel.class);
    }

    @Test
    public void testEasyLoggingEnabled_AnonymousUser() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(true);
        easyExtRedeploymentEventLogHook.beforeDeploy("globalId", "localId");
        verify(modelService, never()).create(EasyEventLogModel.class);
    }

    @Test
    public void testBeforeDeploy_ClusterDisabled() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(currentUser.getUid()).thenReturn("user");
        when(userService.isAnonymousUser(currentUser)).thenReturn(false);
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getUser()).thenReturn(currentUser);
        when(modelService.create(EasyEventLogModel.class)).thenReturn(eventLog);
        when(flexibleSearchService.getModelByExample(eventLog)).thenThrow(mock(ModelNotFoundException.class));
        when(clusterService.isClusteringEnabled()).thenReturn(false);
        easyExtRedeploymentEventLogHook.beforeDeploy("globalId", "localId");
        verify(eventLog, never()).setClusterId(anyInt());
        verify(modelService, atLeastOnce()).save(eventLog);
    }

    @Test
    public void testBeforeDeploy_ClusterEnabled() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(currentUser.getUid()).thenReturn("user");
        when(userService.isAnonymousUser(currentUser)).thenReturn(false);
        EasyEventLogModel eventLog = mock(EasyEventLogModel.class);
        when(eventLog.getUser()).thenReturn(currentUser);
        when(modelService.create(EasyEventLogModel.class)).thenReturn(eventLog);
        when(flexibleSearchService.getModelByExample(eventLog)).thenThrow(mock(ModelNotFoundException.class));
        when(clusterService.isClusteringEnabled()).thenReturn(true);
        when(clusterService.getClusterId()).thenReturn(0);
        when(clusterService.getClusterGroups()).thenReturn(List.of("backoffice"));
        easyExtRedeploymentEventLogHook.beforeDeploy("globalId", "localId");
        verify(eventLog, atLeastOnce()).setClusterId(clusterService.getClusterId());
        verify(modelService, atLeastOnce()).save(eventLog);
    }
}