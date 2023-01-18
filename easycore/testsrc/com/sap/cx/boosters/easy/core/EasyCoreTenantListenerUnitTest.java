/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easy.core.tenant.startup.EasyCoreTenantListener;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@UnitTest
public class EasyCoreTenantListenerUnitTest {

    private static final String REPOSITORY_CODE = "demo";

    private Tenant currentTenant;

    private EasyRepositoryService easyRepositoryService;

    private TenantListener easyCoreTenantListener;

    private GenericDao<EasyRepositoryModel> repositoryDao;

    private EasyRepositoryModel repository;

    private EasyExtensionActionParameters parameters;

    @Before
    public void setUp() throws Exception {
        currentTenant = mock(Tenant.class);
        easyRepositoryService = mock(EasyRepositoryService.class);
        repositoryDao = mock(GenericDao.class);
        easyCoreTenantListener = new EasyCoreTenantListener(currentTenant, easyRepositoryService, repositoryDao);
        repository = mock(EasyRepositoryModel.class);
        given(repository.getCode()).willReturn(REPOSITORY_CODE);
        parameters =
                EasyExtensionActionParameters.instance()
                        .withInitImpexEnabled(false)
                        .withInitScriptEnabled(true)
                        .withInitPropertiesEnabled(true)
                        .withLoadBeansEnabled(true);

        doNothing().when(easyRepositoryService).installExtensions(any(), any(), anyBoolean());

    }

    @Test
    public void afterTenantStartUp_NotCurrentTenant() throws EasyCoreException {
        Tenant tenant = mock(Tenant.class);
        easyCoreTenantListener.afterTenantStartUp(tenant);
        verify(easyRepositoryService, never()).installExtensions(repository, parameters, true);
    }

    @Test
    public void afterTenantStartUp_RepositoryNotConfigured() throws EasyCoreException {
        given(repositoryDao.find(Map.of(EasyRepositoryModel.VALIDATED, Boolean.TRUE))).willReturn(Collections.emptyList());
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyRepositoryService, never()).installExtensions(repository, parameters, true);
    }

    @Test
    public void afterTenantStartUp() throws EasyCoreException {
        given(repositoryDao.find(Map.of(EasyRepositoryModel.VALIDATED, Boolean.TRUE))).willReturn(Collections.singletonList(repository));
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyRepositoryService, atLeastOnce()).installExtensions(repository, parameters, true);
    }
}