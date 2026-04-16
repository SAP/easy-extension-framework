package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.ExtensionInfo;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
import org.apache.commons.collections4.CollectionUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.annotation.Resource;
import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@IntegrationTest
@Transactional
@TestInstance(Lifecycle.PER_CLASS)
class LocalRepositoryProviderTest extends ServicelayerJUnit5BaseTest {

    private static final String REPO_CODE = "local-test-repository";

    @Resource
    private EasyRepositoryProvider<EasyLocalRepositoryModel> easyLocalRepositoryProvider;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @BeforeEach
    void setUp() {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, REPO_CODE));
        if (CollectionUtils.isEmpty(repositories)) {
            final EasyLocalRepositoryModel localRepository = modelService.create(EasyLocalRepositoryModel.class);
            localRepository.setCode(REPO_CODE);
            localRepository.setName("Local Test Repository");
            localRepository.setSourceLocation(getLocalTestRepoPath());
            modelService.save(localRepository);
        }
    }

    @AfterEach
    void tearDown() {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, REPO_CODE));
        if (CollectionUtils.isNotEmpty(repositories)) {
            modelService.removeAll(repositories);
        }
    }

    // -------------------------------------------------------------------------
    // Provider operations — parameterized over action and assertion
    // -------------------------------------------------------------------------

    /**
     * Each row: (description, pullFirst, action)
     * action receives the resolved repository and performs its own assertions.
     */
    Stream<Arguments> providerOperationParameters() {
        return Stream.of(
                Arguments.of(
                        "getLatestFromRepository populates extensions",
                        false,
                        (RepositoryAction) repo -> {
                            easyLocalRepositoryProvider.getLatestFromRepository(repo);
                            assertNotNull(repo.getExtensions(),
                                    "Extensions must not be null after getLatestFromRepository");
                        }
                ),
                Arguments.of(
                        "repositoryExists does not throw",
                        false,
                        (RepositoryAction) repo -> assertDoesNotThrow(
                                () -> easyLocalRepositoryProvider.repositoryExists(repo),
                                "repositoryExists must not throw")
                ),
                Arguments.of(
                        "getRepositoryVersion returns non-null after pull",
                        true,
                        (RepositoryAction) repo -> assertNotNull(
                                easyLocalRepositoryProvider.getRepositoryVersion(repo),
                                "Repository version must not be null after pull")
                )
        );
    }

    @ParameterizedTest(name = "providerOperation [{index}] {0}")
    @MethodSource("providerOperationParameters")
    void providerOperation(final String description,
                                  final boolean pullFirst,
                                  final RepositoryAction action) throws Exception {
        final EasyLocalRepositoryModel repo = resolveRepository();
        if (pullFirst) {
            easyLocalRepositoryProvider.getLatestFromRepository(repo);
        }
        action.execute(repo);
    }

    // -------------------------------------------------------------------------
    // getRepositoryVersion stability after modification
    // -------------------------------------------------------------------------

    @ParameterizedTest(name = "repositoryVersionStability [{index}] {0}")
    @ValueSource(strings = {"version must be stable across pull cycles for local repo"})
    void repositoryVersionStability(final String description) throws EasyCoreException {
        final EasyLocalRepositoryModel repo = resolveRepository();
        final String versionBefore = easyLocalRepositoryProvider.getRepositoryVersion(repo);
        easyLocalRepositoryProvider.getLatestFromRepository(repo);
        final String versionAfter = easyLocalRepositoryProvider.getRepositoryVersion(repo);
        assertEquals(versionBefore, versionAfter,
                "Version must be stable across pull cycles for: " + description);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    @FunctionalInterface
    public interface RepositoryAction {
        void execute(EasyLocalRepositoryModel repo) throws Exception;
    }

    private EasyLocalRepositoryModel resolveRepository() {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, REPO_CODE));
        assertNotNull(repositories, "Repository list must not be null for code: " + REPO_CODE);
        assertFalse(repositories.isEmpty(), "Repository list must not be empty for code: " + REPO_CODE);
        assertEquals(1, repositories.size(), "Exactly one repository must exist for code: " + REPO_CODE);
        return (EasyLocalRepositoryModel) repositories.getFirst();
    }

    private static String getLocalTestRepoPath() {
        final Optional<String> extensionPath = ConfigUtil.getPlatformConfig(Registry.class)
                .getExtensionInfosInBuildOrder().stream()
                .filter(extensionInfo -> EasyCoreConstants.EXTENSIONNAME.equals(extensionInfo.getName()))
                .map(ExtensionInfo::getExtensionDirectory)
                .map(File::getAbsolutePath)
                .findFirst();
        return extensionPath
                .map(s -> String.format("%s/%s", s, "resources/easycore/test/repository/providers/local/localrepository"))
                .orElseThrow(() -> new UnknownIdentifierException("Extension path doesn't exist."));
    }
}
