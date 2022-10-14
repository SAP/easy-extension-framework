/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.initMocks;

@UnitTest
public class EasyCoreTenantListenerUnitTest {

    private static final String SECRET = "secret";

    private Tenant currentTenant;

    private ConfigurationService configurationService;

    private Configuration configuration;

    private EasyExtensionService easyExtensionService;

    private TenantListener easyCoreTenantListener;

    private KeyGenerator easyExtensionDeploymentIdGenerator;

    @Before
    public void setUp(){
        currentTenant = mock(Tenant.class);
        easyExtensionService = mock(EasyExtensionService.class);
        configuration = mock(Configuration.class);
        easyExtensionDeploymentIdGenerator = mock(KeyGenerator.class);
        configurationService = mock(ConfigurationService.class);
        easyCoreTenantListener = new EasyCoreTenantListener(currentTenant, easyExtensionService, configurationService, easyExtensionDeploymentIdGenerator);
        given(easyExtensionDeploymentIdGenerator.generate()).willReturn("globalId");
        given(configurationService.getConfiguration()).willReturn(configuration);
        given(configuration.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET)).willReturn(SECRET);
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
    public void afterTenantStartUp_RepositoryUrlNotConfigured() throws EasyCoreException {
        given(easyExtensionService.loadEasyExtensionsAtStartup()).willReturn(Boolean.TRUE);
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyExtensionService, never()).reloadEasyExtensions(SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void afterTenantStartUp() throws EasyCoreException {
        given(easyExtensionService.loadEasyExtensionsAtStartup()).willReturn(Boolean.TRUE);
        given(configuration.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL)).willReturn("test-url");
        easyCoreTenantListener.afterTenantStartUp(currentTenant);
        verify(easyExtensionService, atLeastOnce()).reloadEasyExtensions(SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
    }
}