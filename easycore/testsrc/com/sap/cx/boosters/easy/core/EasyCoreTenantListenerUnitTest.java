/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.Map;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@UnitTest
public class EasyCoreTenantListenerUnitTest {

    private static final String SECRET = "secret";

    private Tenant currentTenant;

    private EasyExtensionService easyExtensionService;

    private TenantListener easyCoreTenantListener;

    private KeyGenerator easyExtensionDeploymentIdGenerator;

    private GenericDao<RepositoryModel> repositoryDao;

    private RepositoryModel repository;

    @Before
    public void setUp() throws Exception {
        currentTenant = mock(Tenant.class);
        easyExtensionService = mock(EasyExtensionService.class);
        Configuration configuration = mock(Configuration.class);
        easyExtensionDeploymentIdGenerator = mock(KeyGenerator.class);
        ConfigurationService configurationService = mock(ConfigurationService.class);
        repositoryDao = (GenericDao<RepositoryModel>) mock(DefaultGenericDao.class);
        easyCoreTenantListener = new EasyCoreTenantListener(currentTenant, easyExtensionService, configurationService
                , repositoryDao);
        given(easyExtensionDeploymentIdGenerator.generate()).willReturn("globalId");
        given(configurationService.getConfiguration()).willReturn(configuration);
        repository = mock(RepositoryModel.class);
        given(repository.getCode()).willReturn("demo");

        doNothing().when(easyExtensionService).reloadEasyExtensions(anyString(), anyString());
    }

    @Test
    public void afterTenantStartUp_NotCurrentTenant() {
        Tenant tenant = mock(Tenant.class);
        easyCoreTenantListener.afterTenantStartUp(tenant);
        verify(easyExtensionService, never()).loadEasyExtensionsAtStartup();
    }

    @Test
    public void afterTenantStartUp_ReloadOnStartupDisabled() throws EasyCoreException {
        given(easyExtensionService.loadEasyExtensionsAtStartup()).willReturn(Boolean.FALSE);
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyExtensionService, never()).reloadEasyExtensions(SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void afterTenantStartUp_RepositoryNotConfigured() throws EasyCoreException {
        given(repositoryDao.find(Map.of(RepositoryModel.VALIDATED, Boolean.TRUE))).willReturn(Collections.emptyList());
        given(easyExtensionService.loadEasyExtensionsAtStartup()).willReturn(Boolean.TRUE);
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyExtensionService, never()).reloadEasyExtensions(SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void afterTenantStartUp() throws EasyCoreException {
        given(repositoryDao.find(Map.of(RepositoryModel.VALIDATED, Boolean.TRUE))).willReturn(Collections.singletonList(repository));
        given(easyExtensionService.loadEasyExtensionsAtStartup()).willReturn(Boolean.TRUE);
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyExtensionService, atLeastOnce()).reloadEasyExtensions(SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
    }
}