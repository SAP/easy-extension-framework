/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook.impl;

import com.sap.cx.boosters.easy.core.eventlogs.impl.EasyEventLoggerImpl;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.initMocks;

@UnitTest
public class EasyExtRedeploymentEventLogHookUnitTest {

    @InjectMocks
    private EasyEventLoggerImpl easyEventLogger;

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
    private EasyGitRepositoryModel repository;

    @Before
    public void setUp() throws Exception {
        easyEventLogger = new EasyEventLoggerImpl();
        initMocks(this);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(repository.getBranch()).thenReturn("main");
        when(repository.getLocation()).thenReturn("demo");
        when(easyGitService.getCommitId(repository.getLocation())).thenReturn("h87y8b87g8");
    }
}