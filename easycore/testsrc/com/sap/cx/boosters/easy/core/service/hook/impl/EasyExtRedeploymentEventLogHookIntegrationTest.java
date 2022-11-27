/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook.impl;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatus;
import com.sap.cx.boosters.easy.core.eventlogs.impl.EasyEventLoggerImpl;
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
    private EasyEventLoggerImpl eventLogger;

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
        when(easyGitService.getEasyExtensionsRootDir()).thenReturn("test");
        when(easyGitService.getCommitId("test")).thenReturn("78g8g87th877tg78");

        repository = new RepositoryModel();
        repository.setBranch("main");
        repository.setLocation("test");
    }
}