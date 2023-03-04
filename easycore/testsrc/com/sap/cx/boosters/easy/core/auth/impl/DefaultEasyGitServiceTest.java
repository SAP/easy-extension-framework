/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.auth.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.git.impl.DefaultEasyGitService;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.configuration.Configuration;
import org.apache.commons.io.FileUtils;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


/**
 *
 */
@UnitTest
public class DefaultEasyGitServiceTest {
    private static final String GIT_TEMP_DIR = "git_service_test";

    @InjectMocks
    private DefaultEasyGitService easyGitService;

    @Mock
    private ConfigurationService configurationService;
    @Mock
    private Configuration configuration;

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @Before
    public void setUp() throws Exception {
        easyGitService = new DefaultEasyGitService();
        MockitoAnnotations.initMocks(this);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getString("easy.extensions_repo.url"))
                .thenReturn("https://github.com/YannickRobin/easy_extensions_demo.git");
        when(configuration.getString("easy.extensions_repo.branch")).thenReturn("");

    }

    @Test
    public void testPullRepo() throws Exception {
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        // given
        given(repository.getUrl()).willReturn("https://github.com/YannickRobin/easy_extensions_demo.git");
        given(repository.getLocation()).willReturn("/easyextensiondemo");
        given(easyCoreHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());

        // when
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(GIT_STATUS.DONE, status);
        assertTrue(Path.of(easyCoreHelper.getRepositoryBaseDirectory(), repository.getLocation(), "README.md").toFile().exists());
    }

    @Test
    public void testCheckout() throws Exception {
        // given
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        given(repository.getUrl()).willReturn("https://github.com/YannickRobin/easy_extensions_demo.git");
        given(repository.getLocation()).willReturn("/easyextensiondemo");
        given(easyCoreHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());
        // when
        // First time
        easyGitService.pullRepo(repository);
        given(repository.getBranch()).willReturn("main");
        // Second time
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(GIT_STATUS.DONE, status);
        assertTrue(Path.of(easyCoreHelper.getRepositoryBaseDirectory(), repository.getLocation(), "README.md").toFile().exists());
    }

    @Test
    public void testPullRepoWithBranch() throws Exception {
        // given
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        given(repository.getUrl()).willReturn("https://github.com/YannickRobin/easy_extensions_demo.git");
        given(repository.getBranch()).willReturn("test");
        given(repository.getLocation()).willReturn("/easyextensiondemo");
        given(easyCoreHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());
        // when

        // when
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(GIT_STATUS.DONE, status);
        assertTrue(Path.of(easyCoreHelper.getRepositoryBaseDirectory(), repository.getLocation(), "README.md").toFile().exists());
    }

    @Test
    public void testInvalidURI() throws Exception {
        // given
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        given(repository.getUrl()).willReturn("InvalidUrl");
        given(repository.getBranch()).willReturn("test");
        given(repository.getLocation()).willReturn("/easyextensiondemo");
        given(easyCoreHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());

        // when
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(GIT_STATUS.INVALID_URL, status);
    }

    @Test
    public void testAuthenticationRequired() throws Exception {
        // given
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        given(repository.getUrl()).willReturn("https://github.com/eclipse/jgit_auth_required.git");
        given(repository.getLocation()).willReturn("/easyextensiondemo");
        given(easyCoreHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());

        // when
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(GIT_STATUS.NOT_AUTHORIZED, status);
    }

    @Test
    public void testBranchNoFound() throws Exception {
        // given
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        given(repository.getUrl()).willReturn("https://github.com/YannickRobin/easy_extensions_demo.git");
        given(repository.getBranch()).willReturn("notfound");
        given(repository.getLocation()).willReturn("/easyextensiondemo");
        given(easyCoreHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());

        // when
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(GIT_STATUS.BRANCH_NOT_FOUND, status);
    }

    private String getEmptyTempDir() {
        final File tmpDir = getTempDir();

        try {
            FileUtils.deleteDirectory(tmpDir);
        } catch (final IOException e) {
            e.printStackTrace();
        }

        return tmpDir.getAbsolutePath();
    }

    private File getTempDir() {
        final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();
        return new File(platformTempDir, GIT_TEMP_DIR);
    }

}