/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.auth.hook.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.logging.eventlogs.impl.EasyEventLoggerImpl;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.Before;

import javax.annotation.Resource;

import static org.mockito.Mockito.mock;

@IntegrationTest
public class EasyExtRedeploymentEventLogHookIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyEventLoggerImpl eventLogger;

    @Resource
    private UserService userService;

    @Resource
    private FlexibleSearchService flexibleSearchService;

    private EasyExtension easyExtension;

    private EasyGitRepositoryModel repository;

    @Before
    public void setUp() {
        easyExtension = EasyExtension.instance();
        easyExtension.setName("test");
        repository = new EasyGitRepositoryModel();
        repository.setBranch("main");
        repository.setLocation("test");
    }
}