/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook.impl;

import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.mockito.Matchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyExtRedeploymentEventLogHookUnitTest {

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

    @Mock
    private RepositoryModel repository;

    @Before
    public void setUp() throws Exception {
        easyExtRedeploymentEventLogHook = new EasyExtRedeploymentEventLogHook();
        openMocks(this).close();
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(repository.getBranch()).thenReturn("main");
        when(repository.getLocation()).thenReturn("demo");
        when(easyGitService.getCommitId(repository.getLocation())).thenReturn("h87y8b87g8");
    }

    @Test
    public void testServerStartupLoggingDisabled() {
        easyExtRedeploymentEventLogHook.setLogStartupEasyEvents(false);
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(true);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, "globalId", "localId");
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
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, "globalId", "localId");
        verify(modelService, atLeastOnce()).save(eventLog);
    }

    @Test
    public void testEasyLoggingDisabled() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(false);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(false);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, "globalId", "localId");
        verify(modelService, never()).create(EasyEventLogModel.class);
    }

    @Test
    public void testEasyLoggingDisabled_AnonymousUser() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(false);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(true);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, "globalId", "localId");
        verify(modelService, never()).create(EasyEventLogModel.class);
    }

    @Test
    public void testEasyLoggingEnabled_AnonymousUser() {
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        UserModel currentUser = mock(UserModel.class);
        when(userService.getCurrentUser()).thenReturn(currentUser);
        when(userService.isAnonymousUser(currentUser)).thenReturn(true);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, "globalId", "localId");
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
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, "globalId", "localId");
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
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, "globalId", "localId");
        verify(eventLog, atLeastOnce()).setClusterId(clusterService.getClusterId());
        verify(modelService, atLeastOnce()).save(eventLog);
    }
}