/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@UnitTest
public class EasyCoreTenantListenerUnitTest {

    private static final String REPOSITORY_CODE = "demo";

    private Tenant currentTenant;

    private EasyExtensionService easyExtensionService;

    private TenantListener easyCoreTenantListener;

    private GenericDao<EasyRepositoryModel> repositoryDao;

    private EasyRepositoryModel repository;

    private EasyExtensionActionParameters parameters;

    @Before
    public void setUp() throws Exception {
        currentTenant = mock(Tenant.class);
        easyExtensionService = mock(EasyExtensionService.class);
        repositoryDao = (GenericDao<EasyRepositoryModel>) mock(DefaultGenericDao.class);
        easyCoreTenantListener = new EasyCoreTenantListener(currentTenant, easyExtensionService, repositoryDao);
        repository = mock(EasyRepositoryModel.class);
        given(repository.getCode()).willReturn(REPOSITORY_CODE);
        parameters =
                EasyExtensionActionParameters.instance()
                        .withInitImpexEnabled(false)
                        .withInitScriptEnabled(true)
                        .withInitPropertiesEnabled(true)
                        .withLoadBeansEnabled(true);

        doNothing().when(easyExtensionService).reloadEasyExtensions(any(), anyString());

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
        verify(easyExtensionService, never()).reloadEasyExtensions(parameters, REPOSITORY_CODE);
    }

    @Test
    public void afterTenantStartUp_RepositoryNotConfigured() throws EasyCoreException {
        given(repositoryDao.find(Map.of(EasyRepositoryModel.VALIDATED, Boolean.TRUE))).willReturn(Collections.emptyList());
        given(easyExtensionService.loadEasyExtensionsAtStartup()).willReturn(Boolean.TRUE);
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyExtensionService, never()).reloadEasyExtensions(parameters, REPOSITORY_CODE);
    }

    @Test
    public void afterTenantStartUp() throws EasyCoreException {
        given(repositoryDao.find(Map.of(EasyRepositoryModel.VALIDATED, Boolean.TRUE))).willReturn(Collections.singletonList(repository));
        given(easyExtensionService.loadEasyExtensionsAtStartup()).willReturn(Boolean.TRUE);
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyExtensionService, atLeastOnce()).reloadEasyExtensions(parameters, REPOSITORY_CODE);
    }
}