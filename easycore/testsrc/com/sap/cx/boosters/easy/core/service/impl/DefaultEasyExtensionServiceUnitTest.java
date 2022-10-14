/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtRedeploymentHook;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Collections;

import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.MockitoAnnotations.initMocks;

@UnitTest
public class DefaultEasyExtensionServiceUnitTest {

    private static final String EASY_ENABLED = "easy.enabled";
    private static final String SECRET = "secret";
    private static final String EXTENSION_DIR = "extensionDir";
    @Mock
    private ConfigurationService configurationService;

    @Mock
    private EasyGitService easyGitService;

    @Mock
    private Configuration configuration;

    @Mock
    private EasyExtRedeploymentHook easyExtRedeploymentHook;

    @Mock
    private KeyGenerator easyExtensionDeploymentIdGenerator;


    @InjectMocks
    private DefaultEasyExtensionService easyExtensionService;

    @Before
    public void setUp() {
        easyExtensionService = new DefaultEasyExtensionService();
        initMocks(this);
        easyExtensionService.setRedeploymentHooks(Collections.singletonList(easyExtRedeploymentHook));
        given(configurationService.getConfiguration()).willReturn(configuration);
        given(easyExtensionDeploymentIdGenerator.generate()).willReturn("globalId");
    }

    @Test(expected = EasyCoreException.class)
    public void reloadEasyExtensions_EasyDisabled() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.FALSE);

        easyExtensionService.reloadEasyExtensions(SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void reloadEasyExtensions() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        String secret = SECRET;
        String extensionDir = EXTENSION_DIR;
        given(easyGitService.getEasyExtensionsDir()).willReturn(extensionDir);
        try {
            easyExtensionService.reloadEasyExtensions(secret, easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException exception) {
            // Possible exception if the test is executed without an active tenant.
        }

        verify(easyGitService, atLeastOnce()).pullRepo(extensionDir, secret);
    }

    @Test(expected = EasyCoreException.class)
    public void testReloadEasyExtensionsWithParameters_EasyDisabled() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.FALSE);

        easyExtensionService.reloadEasyExtensions(true, true, true, true, true, SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
    }

    @Test
    public void testReloadEasyExtensions_ExceptionFromPullRepo() {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        try {
            String extensionDir = EXTENSION_DIR;
            given(easyGitService.getEasyExtensionsDir()).willReturn(extensionDir);
            given(easyGitService.pullRepo(extensionDir, SECRET)).willThrow(new EasyCoreException("Error"));
            given(easyExtensionDeploymentIdGenerator.generate()).willReturn("0000000");
            easyExtensionService.reloadEasyExtensions(true, true, true, true, true, SECRET, easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (EasyCoreException e) {
            verify(easyExtRedeploymentHook, atLeastOnce()).afterException("0000000", null, e);
        }
    }

    @Test
    public void testReloadEasyExtensionsWithParametersWithoutPullRepo() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        String secret = SECRET;
        String extensionDir = EXTENSION_DIR;
        given(easyGitService.getEasyExtensionsDir()).willReturn(extensionDir);
        try {
            easyExtensionService.reloadEasyExtensions(false, true, true, true, true, secret,
                    easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException exception) {
            // Possible exception if the test is executed without an active tenant.
        }
        verify(easyGitService, never()).pullRepo(extensionDir, secret);
    }
    @Test
    public void testReloadEasyExtensionsWithParameters() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        String secret = SECRET;
        String extensionDir = EXTENSION_DIR;
        given(easyGitService.getEasyExtensionsDir()).willReturn(extensionDir);
        try {
            easyExtensionService.reloadEasyExtensions(true, true, true, true, true, secret, easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException exception) {
            // Possible exception if the test is executed without an active tenant.
        }
        verify(easyGitService, times(1)).pullRepo(extensionDir, secret);
    }

    @Test
    public void testReloadEasyExtensionsWithConfiguredParallelism() throws EasyCoreException {
        given(configuration.getBoolean(EASY_ENABLED, true)).willReturn(Boolean.TRUE);
        String secret = SECRET;
        String extensionDir = EXTENSION_DIR;
        given(configuration.getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM)).willReturn("2");
        given(easyGitService.getEasyExtensionsDir()).willReturn(extensionDir);
        try {
            easyExtensionService.reloadEasyExtensions(true, true, true, true, true, secret, easyExtensionDeploymentIdGenerator.generate().toString());
        } catch (IllegalStateException exception) {
            // Possible exception if the test is executed without an active tenant.
        }
        verify(easyGitService, times(1)).pullRepo(extensionDir, secret);
    }

}