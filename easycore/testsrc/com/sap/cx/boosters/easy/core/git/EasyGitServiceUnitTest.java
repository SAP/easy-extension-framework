/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.git;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.git.impl.DefaultEasyGitService;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.configuration2.Configuration;
import org.apache.commons.io.FileUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
class EasyGitServiceUnitTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyGitServiceUnitTest.class);

    private static final String GIT_TEMP_DIR   = "git_service_test";
    private static final String DEMO_REPO_URL  = "https://github.com/YannickRobin/easy_extensions_demo.git";
    private static final String REPO_LOCATION  = "/easyextensiondemo";
    private static final String README_FILE    = "README.md";

    @InjectMocks
    private DefaultEasyGitService easyGitService;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    @Mock
    private EasyConfigurationHelper easyConfigurationHelper;

    @BeforeEach
    void setUp() throws Exception {
        easyGitService = new DefaultEasyGitService();
        openMocks(this).close();
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getString("easy.extensions_repo.url")).thenReturn(DEMO_REPO_URL);
        when(configuration.getString("easy.extensions_repo.branch")).thenReturn("");
    }

    // -------------------------------------------------------------------------
    // pullRepo — parameterized over url / branch / expectedStatus / expectFile
    // -------------------------------------------------------------------------

    static Stream<Arguments> pullRepoParameters() {
        return Stream.of(
                Arguments.of("pull default branch",          DEMO_REPO_URL,                                       null,       REPO_LOCATION, GIT_STATUS.DONE,            true),
                Arguments.of("pull explicit branch 'test'",  DEMO_REPO_URL,                                       "test",     REPO_LOCATION, GIT_STATUS.DONE,            true),
                Arguments.of("invalid URL",                  "InvalidUrl",                                        "test",     REPO_LOCATION, GIT_STATUS.INVALID_URL,     false),
                Arguments.of("authentication required",      "https://github.com/eclipse/jgit_auth_required.git", null,       REPO_LOCATION, GIT_STATUS.NOT_AUTHORIZED,  false),
                Arguments.of("branch not found",             DEMO_REPO_URL,                                       "notfound", REPO_LOCATION, GIT_STATUS.BRANCH_NOT_FOUND, false)
        );
    }

    @ParameterizedTest(name = "pullRepo [{index}] {0}")
    @MethodSource("pullRepoParameters")
    void pullRepo(final String description,
                         final String url,
                         final String branch,
                         final String location,
                         final GIT_STATUS expectedStatus,
                         final boolean expectReadme) throws Exception {
        // given
        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        given(repository.getUrl()).willReturn(url);
        given(repository.getBranch()).willReturn(branch);
        given(repository.getLocation()).willReturn(location);
        given(easyConfigurationHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());

        // when
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(expectedStatus, status, "Git status must match expected for: " + description);
        if (expectReadme) {
            assertTrue(
                    Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), location, README_FILE).toFile().exists(),
                    README_FILE + " must exist after successful pull for: " + description);
        }
    }

    // -------------------------------------------------------------------------
    // checkout — pull once without branch, then again with branch
    // -------------------------------------------------------------------------

    static Stream<Arguments> checkoutParameters() {
        return Stream.of(
                Arguments.of(DEMO_REPO_URL, "main", REPO_LOCATION, GIT_STATUS.DONE)
        );
    }

    @ParameterizedTest(name = "checkout [{index}] url={0}, branch={1}, location={2}, expectedStatus={3}")
    @MethodSource("checkoutParameters")
    void checkout(final String url,
                         final String branch,
                         final String location,
                         final GIT_STATUS expectedStatus) throws Exception {
        // given
        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        given(repository.getUrl()).willReturn(url);
        given(repository.getLocation()).willReturn(location);
        given(easyConfigurationHelper.getRepositoryBaseDirectory()).willReturn(getEmptyTempDir());

        // when — first pull (no branch)
        easyGitService.pullRepo(repository);
        given(repository.getBranch()).willReturn(branch);

        // when — second pull (with branch)
        final GIT_STATUS status = easyGitService.pullRepo(repository);

        // then
        assertEquals(expectedStatus, status, "Git status must match expected after checkout");
        assertTrue(
                Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), location, README_FILE).toFile().exists(),
                README_FILE + " must exist after checkout");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String getEmptyTempDir() {
        final File tmpDir = getTempDir();
        try {
            FileUtils.deleteDirectory(tmpDir);
        } catch (final IOException e) {
            LOG.error("Exception occurred while retrieving the empty temp directory", e);
        }
        return tmpDir.getAbsolutePath();
    }

    private File getTempDir() {
        final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();
        return new File(platformTempDir, GIT_TEMP_DIR);
    }

}