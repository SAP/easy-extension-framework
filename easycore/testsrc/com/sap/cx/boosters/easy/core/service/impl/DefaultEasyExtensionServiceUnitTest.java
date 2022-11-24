/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtRedeploymentHook;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionInitHook;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Collections;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class DefaultEasyExtensionServiceUnitTest {

    private static final String EASY_ENABLED = "easy.enabled";

    @Mock
    private EasyGitService easyGitService;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private DefaultGenericDao<RepositoryModel> repositoryGenericDao;

    @Mock
    private ModelService modelService;

    @Mock
    private KeyGenerator easyExtensionDeploymentIdGenerator;

    @Mock
    private Configuration configuration;

    @Mock
    private EasyExtRedeploymentHook easyExtRedeploymentHook;

    @Mock
    private EasyExtensionInitHook initHook;

    @Mock
    private RepositoryModel repository;

    @InjectMocks
    private DefaultEasyExtensionService easyExtensionService;

    @Before
    public void setUp() throws Exception {
        easyExtensionService = new DefaultEasyExtensionService();
        openMocks(this).close();
        easyExtensionService.setRedeploymentHooks(Collections.singletonList(easyExtRedeploymentHook));
        doNothing().when(easyExtRedeploymentHook).beforeDeploy(any(), anyString(), anyString());
        doNothing().when(easyExtRedeploymentHook).beforeExtensionDeploy(anyString(), any());
        doNothing().when(easyExtRedeploymentHook).afterExtensionDeployed(anyString(), any());
        doNothing().when(easyExtRedeploymentHook).afterException(any(), any(), any());
        doNothing().when(initHook).beforeInit(any());
        doNothing().when(initHook).afterInit(any());
        easyExtensionService.setInitHooks(Collections.singletonList(initHook));
        given(configurationService.getConfiguration()).willReturn(configuration);
        given(easyExtensionDeploymentIdGenerator.generate()).willReturn("globalId");
        doNothing().when(modelService).save(any());

        given(repository.getCode()).willReturn("test");
        given(repository.getLocation()).willReturn(Utilities.getPlatformTempDir().getAbsolutePath());
        given(repositoryGenericDao.find(Map.of(RepositoryModel.CODE, repository.getCode()))).willReturn(Collections.singletonList(repository));

    }

    @Test(expected = EasyCoreException.class)
    public void reloadEasyExtensions_EasyDisabled() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.FALSE);
        easyExtensionService.reloadEasyExtensions(repository.getCode(), easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void reloadEasyExtensions_NoPullRepo() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);

        try {
            easyExtensionService.reloadEasyExtensions(repository.getCode(),
                    easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException ignored) {
            // Possible exception if the test is executed without an active tenant.
        }

        verify(easyGitService, never()).pullRepo(repository);
    }

    @Test
    public void reloadEasyExtensions() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        given(easyGitService.pullRepo(repository)).willReturn(EasyCoreConstants.GIT_STATUS.DONE);

        try {
            easyExtensionService.reloadEasyExtensions(true, repository.getCode(),
                    easyExtensionDeploymentIdGenerator.generate().toString());

        } catch (IllegalStateException ignored) {
            // Possible exception if the test is executed without an active tenant.
        }
        verify(easyGitService, atLeastOnce()).pullRepo(repository);
        verify(easyExtRedeploymentHook, atLeastOnce()).beforeDeploy(repository,
                easyExtensionDeploymentIdGenerator.generate().toString(), easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test(expected = EasyCoreException.class)
    public void testReloadEasyExtensionsWithParameters_EasyDisabled() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.FALSE);

        easyExtensionService.reloadEasyExtensions(EasyExtensionReloadParameters.instance().withPullRepository(true).withInitProperties(true)
                        .withLoadBeans(true).withInitScript(true).withInitImpex(true), repository.getCode(),
                easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test(expected = EasyCoreException.class)
    public void testReloadEasyExtensions_ExceptionFromPullRepo() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        given(easyGitService.pullRepo(repository)).willThrow(new EasyCoreException("Error"));

        easyExtensionService.reloadEasyExtensions(EasyExtensionReloadParameters.instance().withPullRepository(true).withInitProperties(true)
                        .withLoadBeans(true).withInitScript(true).withInitImpex(true), repository.getCode(),
                easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void testReloadEasyExtensionsWithParametersWithoutPullRepo() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        try {
            easyExtensionService.reloadEasyExtensions(EasyExtensionReloadParameters.instance().withPullRepository(false).withInitProperties(true)
                            .withLoadBeans(true).withInitScript(true).withInitImpex(true), repository.getCode(),
                    easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException exception) {
            // Possible exception if the test is executed without an active tenant.
        }
        verify(easyGitService, never()).pullRepo(repository);
    }

    @Test
    public void testReloadEasyExtensionsWithParameters() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        given(easyGitService.pullRepo(repository)).willReturn(EasyCoreConstants.GIT_STATUS.DONE);

        try {
            easyExtensionService.reloadEasyExtensions(EasyExtensionReloadParameters.instance().withPullRepository(true).withInitProperties(true)
                    .withLoadBeans(true).withInitScript(true).withInitImpex(true), repository.getCode(), easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException exception) {
            // Possible exception if the test is executed without an active tenant.
        }
        verify(easyGitService, atLeastOnce()).pullRepo(repository);
        verify(easyExtRedeploymentHook, atLeastOnce()).beforeDeploy(repository,
                easyExtensionDeploymentIdGenerator.generate().toString(), easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void testReloadEasyExtensionsWithConfiguredParallelism() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        given(configuration.getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM)).willReturn("2");
        doReturn(EasyCoreConstants.GIT_STATUS.DONE).when(easyGitService).pullRepo(repository);
        try {
            easyExtensionService.reloadEasyExtensions(EasyExtensionReloadParameters.instance().withPullRepository(true).withInitProperties(true)
                    .withLoadBeans(true).withInitScript(true).withInitImpex(true), repository.getCode(), easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException exception) {
            // Possible exception if the test is executed without an active tenant.
        }
        verify(easyGitService, atLeastOnce()).pullRepo(repository);
    }

}