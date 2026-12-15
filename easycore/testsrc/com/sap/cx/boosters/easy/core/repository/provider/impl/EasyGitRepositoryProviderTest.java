package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.helper.impl.DefaultEasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
@Transactional
@TestInstance(Lifecycle.PER_CLASS)
public class EasyGitRepositoryProviderTest extends ServicelayerJUnit5BaseTest {

    private static final String REPO_CODE    = "git-test-repository";
    private static final String REPO_CODE_2  = "git-test-repository2";
    private static final String REPO_URL     = "https://github.com/YannickRobin/easy_extensions_demo";
    private static final String REPO_BRANCH  = "main";

    @Resource
    private EasyRepositoryProvider<EasyGitRepositoryModel> easyGitRepositoryProvider;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Resource
    private EasyCoreHelper easyCoreHelper;

    @BeforeEach
    public void setUp() {
        createGitRepositoryIfAbsent(REPO_CODE,   "Git Test Repository");
        createGitRepositoryIfAbsent(REPO_CODE_2, "Git Test Repository2");
    }

    @AfterEach
    public void tearDown() {
        removeRepositoriesByCode(REPO_CODE);
        removeRepositoriesByCode(REPO_CODE_2);
    }

    // -------------------------------------------------------------------------
    // Provider operations — parameterized over action and assertion
    // -------------------------------------------------------------------------

    /**
     * Each row: (description, pullFirst, hashValidationEnabled, action)
     * action is a checked functional interface receiving the resolved repository.
     */
    Stream<Arguments> providerOperationParameters() {
        return Stream.of(
                Arguments.of(
                        "getLatestFromRepository clones to expected path",
                        false, null,
                        (RepositoryAction) repo -> {
                            easyGitRepositoryProvider.getLatestFromRepository(repo);
                            final Path repositoryPath = Path.of(
                                    easyCoreHelper.getRepositoryBaseDirectory(),
                                    easyCoreHelper.sanitize(REPO_CODE));
                            assertTrue(repositoryPath.toFile().exists(),
                                    "Repository path must exist after getLatestFromRepository");
                        }
                ),
                Arguments.of(
                        "validateRepository does not throw",
                        false, null,
                        (RepositoryAction) repo -> assertDoesNotThrow(
                                () -> easyGitRepositoryProvider.repositoryExists(repo),
                                "repositoryExists must not throw")
                ),
                Arguments.of(
                        "getRepositoryVersion returns non-null after pull",
                        true, null,
                        (RepositoryAction) repo -> assertNotNull(
                                easyGitRepositoryProvider.getRepositoryVersion(repo),
                                "Repository version must not be null")
                ),
                Arguments.of(
                        "calculateRepositoryHash returns non-null when hash enabled",
                        true, Boolean.TRUE,
                        (RepositoryAction) repo -> assertNotNull(
                                easyGitRepositoryProvider.calculateRepositoryHash(repo),
                                "Repository hash must not be null")
                ),
                Arguments.of(
                        "validateRepositoryHash does not throw when hash disabled",
                        true, Boolean.FALSE,
                        (RepositoryAction) repo -> assertDoesNotThrow(
                                () -> easyGitRepositoryProvider.validateRepositoryHash(repo),
                                "validateRepositoryHash must not throw when hash validation is disabled")
                )
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("providerOperationParameters")
    public void providerOperation(final String description,
                                  final boolean pullFirst,
                                  final Boolean hashValidationEnabled,
                                  final RepositoryAction action) throws Exception {
        final EasyGitRepositoryModel repo = resolveTestRepository();

        if (pullFirst) {
            easyGitRepositoryProvider.getLatestFromRepository(repo);
        }
        if (hashValidationEnabled != null) {
            setHashValidation(hashValidationEnabled);
        }

        action.execute(repo);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    @FunctionalInterface
    public interface RepositoryAction {
        void execute(EasyGitRepositoryModel repo) throws Exception;
    }

    private EasyGitRepositoryModel resolveTestRepository() {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, REPO_CODE));
        assertNotNull(repositories, "Repository list must not be null for code: " + REPO_CODE);
        assertFalse(repositories.isEmpty(), "Repository list must not be empty for code: " + REPO_CODE);
        assertEquals(1, repositories.size(), "Exactly one repository must exist for code: " + REPO_CODE);
        return (EasyGitRepositoryModel) repositories.getFirst();
    }

    private void createGitRepositoryIfAbsent(final String code, final String name) {
        final List<EasyRepositoryModel> existing = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, code));
        if (CollectionUtils.isEmpty(existing)) {
            final EasyGitRepositoryModel gitRepository = modelService.create(EasyGitRepositoryModel.class);
            gitRepository.setCode(code);
            gitRepository.setName(name);
            gitRepository.setUrl(REPO_URL);
            gitRepository.setBranch(REPO_BRANCH);
            modelService.save(gitRepository);
        }
    }

    private void removeRepositoriesByCode(final String code) {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, code));
        if (CollectionUtils.isNotEmpty(repositories)) {
            modelService.removeAll(repositories);
        }
    }

    private void setHashValidation(final boolean enabled) {
        ((DefaultEasyCoreHelper) easyCoreHelper).setEasyRepositoryCheckHashEnabled(enabled);
    }
}