package com.sap.cx.boosters.easy.core.git;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.Status;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.util.FileSystemUtils;

import jakarta.annotation.Resource;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@IntegrationTest
class EasyGitServiceTest extends ServicelayerJUnit5BaseTest {

    private static final String REPO_CODE     = "test-easy-extension-samples";
    private static final String REPO_NAME     = "Samples";
    private static final String REPO_URL      = "https://github.com/SAP-samples/easy-extension-samples.git";
    private static final String REPO_LOCATION = "/testeasyextensionsamples";
    private static final String REPO_BRANCH   = "main";

    @Resource
    private EasyGitService easyGitService;

    @Resource
    private EasyConfigurationHelper easyConfigurationHelper;

    private EasyGitRepositoryModel repository;

    @BeforeEach
    void setUp() {
        repository = new EasyGitRepositoryModel();
        repository.setCode(REPO_CODE);
        repository.setName(REPO_NAME);
        repository.setUrl(REPO_URL);
        repository.setLocation(REPO_LOCATION);
    }

    @AfterEach
    void tearDown() throws Exception {
        final var repositoryPath = Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), repository.getLocation());
        if (repositoryPath.toFile().exists()) {
            FileSystemUtils.deleteRecursively(repositoryPath);
        }
    }

    // -------------------------------------------------------------------------
    // pullRepo / validate — parameterized over different repo configurations
    // -------------------------------------------------------------------------

    static Stream<Arguments> pullRepoParameters() {
        return Stream.of(
                Arguments.of(REPO_URL, REPO_LOCATION, GIT_STATUS.DONE)
        );
    }

    @ParameterizedTest(name = "pullRepo [{index}] url={0}, location={1}, expectedStatus={2}")
    @MethodSource("pullRepoParameters")
    void pullRepo(final String url, final String location, final GIT_STATUS expectedStatus) throws EasyCoreException {
        repository.setUrl(url);
        repository.setLocation(location);
        final GIT_STATUS gitStatus = easyGitService.pullRepo(repository);
        assertNotNull(gitStatus, "Git status must not be null");
        assertEquals(expectedStatus, gitStatus, "Git status must match expected after pullRepo");
    }

    // -------------------------------------------------------------------------
    // getRepo — pull first, then open the local clone and verify status
    // -------------------------------------------------------------------------

    static Stream<Arguments> getRepoParameters() {
        return Stream.of(
                Arguments.of(REPO_URL, REPO_BRANCH, REPO_LOCATION)
        );
    }

    @ParameterizedTest(name = "getRepo [{index}] url={0}, branch={1}, location={2}")
    @MethodSource("getRepoParameters")
    void getRepo(final String url, final String branch, final String location) throws EasyCoreException, GitAPIException {
        repository.setUrl(url);
        repository.setLocation(location);
        final GIT_STATUS pullStatus = easyGitService.pullRepo(repository);
        assertNotNull(pullStatus, "Git status must not be null after pullRepo");
        assertEquals(GIT_STATUS.DONE, pullStatus, "pullRepo must return DONE before getRepo");

        final String destinationFolder = Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), location).toString();
        final var authentication = new UsernamePasswordCredentialsProvider(StringUtils.EMPTY, StringUtils.EMPTY);
        final Git git = easyGitService.getRepo(url, branch, destinationFolder, authentication);
        assertNotNull(git, "Git instance must not be null");

        final Status status = git.status().call();
        assertNotNull(status, "Git repository status must not be null");
    }

    // -------------------------------------------------------------------------
    // getCommitId — pull first, then verify a commit ID is returned
    // -------------------------------------------------------------------------

    static Stream<Arguments> getCommitIdParameters() {
        return Stream.of(
                Arguments.of(REPO_URL, REPO_LOCATION)
        );
    }

    @ParameterizedTest(name = "getCommitId [{index}] url={0}, location={1}")
    @MethodSource("getCommitIdParameters")
    void getCommitId(final String url, final String location) throws EasyCoreException {
        repository.setUrl(url);
        repository.setLocation(location);
        final GIT_STATUS pullStatus = easyGitService.pullRepo(repository);
        assertNotNull(pullStatus, "Git status must not be null after pullRepo");
        assertEquals(GIT_STATUS.DONE, pullStatus, "pullRepo must return DONE before getCommitId");

        final String commitId = easyGitService.getCommitId(location);
        assertNotNull(commitId, "Commit ID must not be null");
    }

    // -------------------------------------------------------------------------
    // validate — parameterized over different url / branch / credential combos
    // -------------------------------------------------------------------------

    static Stream<Arguments> validateParameters() {
        return Stream.of(
                Arguments.of(REPO_URL, REPO_BRANCH, StringUtils.EMPTY, StringUtils.EMPTY, GIT_STATUS.DONE)
        );
    }

    @ParameterizedTest(name = "validate [{index}] url={0}, branch={1}, expectedStatus={4}")
    @MethodSource("validateParameters")
    void validate(final String url,
                         final String branch,
                         final String username,
                         final String password,
                         final GIT_STATUS expectedStatus) {
        final GIT_STATUS gitStatus = easyGitService.validate(url, branch, username, password);
        assertNotNull(gitStatus, "Git status must not be null");
        assertEquals(expectedStatus, gitStatus, "Git status must match expected after validate");
    }
}