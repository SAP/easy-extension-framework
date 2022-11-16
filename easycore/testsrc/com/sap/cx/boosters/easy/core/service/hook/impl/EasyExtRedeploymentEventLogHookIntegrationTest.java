/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook.impl;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatus;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.collections4.CollectionUtils;
import org.junit.Before;
import org.junit.Test;

import javax.annotation.Resource;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@IntegrationTest
public class EasyExtRedeploymentEventLogHookIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyExtRedeploymentEventLogHook easyExtRedeploymentEventLogHook;

    @Resource
    private UserService userService;

    @Resource
    private FlexibleSearchService flexibleSearchService;

    private EasyExtension easyExtension;

    private RepositoryModel repository;

    @Before
    public void setUp() {
        easyExtension = new EasyExtension();
        easyExtension.setName("test");
        EasyGitService easyGitService = mock(EasyGitService.class);
        easyExtRedeploymentEventLogHook.setEasyGitService(easyGitService);
        when(easyGitService.getEasyExtensionsRootDir()).thenReturn("test");
        when(easyGitService.getCommitId("test")).thenReturn("78g8g87th877tg78");

        repository = new RepositoryModel();
        repository.setBranch("main");
        repository.setLocation("test");
    }

    @Test
    public void testBeforeDeployAnonymousUser() {
        String deploymentId = UUID.randomUUID().toString();
        String globalDeploymentId = UUID.randomUUID().toString();
        userService.setCurrentUser(userService.getAnonymousUser());

        easyExtRedeploymentEventLogHook.beforeDeploy(repository, deploymentId, globalDeploymentId);
        assertNull(getEasyEventLogByDeploymentId(deploymentId));
    }

    @Test
    public void testBeforeDeployEasyEventLoggingDisabled() {
        String deploymentId = UUID.randomUUID().toString();
        String globalDeploymentId = UUID.randomUUID().toString();
        userService.setCurrentUser(userService.getAdminUser());
        easyExtRedeploymentEventLogHook.setLogEasyEvents(false);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, deploymentId, globalDeploymentId);
        assertNull(getEasyEventLogByDeploymentId(deploymentId));
    }

    @Test
    public void testBeforeDeployEasyEventLoggingAtStartupDisabled() {
        String deploymentId = UUID.randomUUID().toString();
        String globalDeploymentId = UUID.randomUUID().toString();
        userService.setCurrentUser(userService.getAnonymousUser());
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        easyExtRedeploymentEventLogHook.setLogStartupEasyEvents(false);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, deploymentId, globalDeploymentId);
        assertNull(getEasyEventLogByDeploymentId(deploymentId));
    }

    @Test
    public void testBeforeDeploy() {
        String deploymentId = UUID.randomUUID().toString();
        String globalDeploymentId = UUID.randomUUID().toString();
        userService.setCurrentUser(userService.getAdminUser());
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        easyExtRedeploymentEventLogHook.setLogStartupEasyEvents(false);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, deploymentId, globalDeploymentId);
        EasyEventLogModel easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        assertEquals(EasyEventStatus.UNKNOWN, easyEventLog.getStatus());
        assertNull(easyEventLog.getEventData());
    }

    @Test
    public void testBeforeExtensionDeploy() {
        String deploymentId = UUID.randomUUID().toString();
        String globalDeploymentId = UUID.randomUUID().toString();
        userService.setCurrentUser(userService.getAdminUser());
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, deploymentId, globalDeploymentId);
        EasyEventLogModel easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        easyExtRedeploymentEventLogHook.beforeExtensionDeploy(deploymentId, easyExtension);
        easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        assertEquals(EasyEventStatus.IN_PROGRESS, easyEventLog.getStatus());
        assertNotNull(easyEventLog.getEventData());
    }

    @Test
    public void testAfterExtensionDeployed() {
        String deploymentId = UUID.randomUUID().toString();
        String globalDeploymentId = UUID.randomUUID().toString();
        userService.setCurrentUser(userService.getAdminUser());
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, deploymentId, globalDeploymentId);
        EasyEventLogModel easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        easyExtRedeploymentEventLogHook.beforeExtensionDeploy(deploymentId, easyExtension);
        easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        easyExtRedeploymentEventLogHook.afterExtensionDeployed(deploymentId, easyExtension);
        easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        assertEquals(EasyEventStatus.COMPLETED, easyEventLog.getStatus());
        assertNotNull(easyEventLog.getEventData());
    }

    @Test
    public void testBeforeExtensionDeploy_NoGlobalDeployment() {
        String deploymentId = UUID.randomUUID().toString();
        easyExtRedeploymentEventLogHook.beforeExtensionDeploy(deploymentId, easyExtension);
        EasyEventLogModel easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNull(easyEventLog);
    }

    @Test
    public void testAfterExtensionDeployed_NoGlobalDeployment() {
        String deploymentId = UUID.randomUUID().toString();
        easyExtRedeploymentEventLogHook.afterExtensionDeployed(deploymentId, easyExtension);
        EasyEventLogModel easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNull(easyEventLog);
    }

    @Test
    public void testAfterException_NoGlobalDeployment() {
        String deploymentId = UUID.randomUUID().toString();
        easyExtRedeploymentEventLogHook.afterException(deploymentId, easyExtension, new EasyCoreException("Error"));
        EasyEventLogModel easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNull(easyEventLog);
    }

    @Test
    public void testAfterException() {
        String deploymentId = UUID.randomUUID().toString();
        String globalDeploymentId = UUID.randomUUID().toString();
        userService.setCurrentUser(userService.getAdminUser());
        easyExtRedeploymentEventLogHook.setLogEasyEvents(true);
        easyExtRedeploymentEventLogHook.beforeDeploy(repository, deploymentId, globalDeploymentId);
        EasyEventLogModel easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        easyExtRedeploymentEventLogHook.beforeExtensionDeploy(deploymentId, easyExtension);
        easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        easyExtRedeploymentEventLogHook.afterException(deploymentId, easyExtension, new EasyCoreException("Error"));
        easyEventLog = getEasyEventLogByDeploymentId(deploymentId);
        assertNotNull(easyEventLog);
        assertEquals(EasyEventStatus.ERROR, easyEventLog.getStatus());
        assertNotNull(easyEventLog.getEventData());
    }

    private EasyEventLogModel getEasyEventLogByDeploymentId(String deploymentId) {
        FlexibleSearchQuery query =
                new FlexibleSearchQuery("SELECT {" + EasyEventLogModel.PK + "} FROM {" +
                        EasyEventLogModel._TYPECODE + "} WHERE {" + EasyEventLogModel.DEPLOYMENTID +
                        "}=?" + EasyEventLogModel.DEPLOYMENTID);
        query.addQueryParameter(EasyEventLogModel.DEPLOYMENTID, deploymentId);
        List<EasyEventLogModel> events = flexibleSearchService.<EasyEventLogModel>search(query).getResult();
        if (CollectionUtils.isEmpty(events)) {
            return null;
        } else {
            return events.get(0);
        }
    }

}