package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.ExtensionInfo;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@IntegrationTest
@TestInstance(Lifecycle.PER_CLASS)
class EasyHelperTest extends ServicelayerJUnit5BaseTest {

    public static final String JUNIT_BASE_INSTALLATION_DIR =
            String.format("%s_%s", EasyCoreConstants.BASE_INSTALLATION_DIR, "junit");

    private static final String REPO_CODE     = "test";
    private static final String REPO_LOCATION = "/test";
    private static final String EXT_PATH      = "/demo";
    private static final String REVISION_A    = "4387hvr834";
    private static final String REVISION_B    = "4287hvr834";

    @Resource
    private EasyHelper easyHelper;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @BeforeEach
    void setUp() {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if (CollectionUtils.isEmpty(repositories)) {
            final EasyLocalRepositoryModel localRepository = modelService.create(EasyLocalRepositoryModel.class);
            localRepository.setCode("local-test-repository");
            localRepository.setName("Local Test Repository");
            localRepository.setSourceLocation(getLocalTestRepoPath());
            modelService.save(localRepository);
        }
    }

    @AfterEach
    void tearDown() {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if (CollectionUtils.isNotEmpty(repositories)) {
            modelService.removeAll(repositories);
        }
    }

    // -------------------------------------------------------------------------
    // formatVersion
    // -------------------------------------------------------------------------

    Stream<Arguments> formatVersionParameters() {
        return Stream.of(
                Arguments.of("repoVersion and extensionVersion",        "4387hvr834",    "0.0.1",           "0.0.1@4387hvr834"),
                Arguments.of("repoVersion is null",                     null,            "0.0.1",           "0.0.1"),
                Arguments.of("repoVersion is empty",                    StringUtils.EMPTY, "0.0.1",         "0.0.1"),
                Arguments.of("extensionVersion already formatted",      "4387hvr834",    "0.0.1@4387hvr834","0.0.1@4387hvr834")
        );
    }

    @ParameterizedTest(name = "formatVersion [{index}] {0}")
    @MethodSource("formatVersionParameters")
    void formatVersion(final String description,
                              final String repositoryVersion,
                              final String extensionVersion,
                              final String expectedVersion) {
        assertEquals(expectedVersion, easyHelper.formatVersion(repositoryVersion, extensionVersion),
                "formatVersion result must match expected for: " + description);
    }

    // -------------------------------------------------------------------------
    // getInstallationDirectory
    // -------------------------------------------------------------------------

    Stream<Arguments> getInstallationDirectoryParameters() {
        final String dataDir = Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath();
        return Stream.of(
                Arguments.of(
                        "installed extension, no currentPhase (legacy) → uses INSTALLED revision as phase segment",
                        buildExtension(REPO_CODE, REPO_LOCATION, true, null,
                                Map.of(ExtensionVersionType.INSTALLED, REVISION_A), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, REVISION_A, "demo").toString()
                ),
                Arguments.of(
                        "installed extension, currentPhase=flip → uses flip as phase segment",
                        buildExtension(REPO_CODE, REPO_LOCATION, true, "flip",
                                Map.of(ExtensionVersionType.INSTALLED, REVISION_A), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flip", "demo").toString()
                ),
                Arguments.of(
                        "installed extension, currentPhase=flip, same INSTALLED+AVAILABLE revision → uses flip",
                        buildExtension(REPO_CODE, REPO_LOCATION, true, "flip",
                                Map.of(ExtensionVersionType.INSTALLED, REVISION_A, ExtensionVersionType.AVAILABLE, REVISION_A), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flip", "demo").toString()
                )
        );
    }

    @ParameterizedTest(name = "getInstallationDirectory [{index}] {0}")
    @MethodSource("getInstallationDirectoryParameters")
    void getInstallationDirectory(final String description,
                                         final EasyExtensionModel extension,
                                         final String expectedDirectory) {
        assertEquals(expectedDirectory, easyHelper.getInstallationDirectory(extension),
                "Installation directory must match expected for: " + description);
    }

    @Test
    void getInstallationDirectory_ofAnExtensionThatIsNotInstalled_isRefused() {
        final EasyExtensionModel extension = buildExtension(REPO_CODE, REPO_LOCATION, false, null,
                Map.of(ExtensionVersionType.AVAILABLE, REVISION_A), EXT_PATH);

        assertThrows(EasySystemException.class, () -> easyHelper.getInstallationDirectory(extension));
    }

    // -------------------------------------------------------------------------
    // getAvailableVersionDirectory
    // -------------------------------------------------------------------------

    Stream<Arguments> getAvailableVersionDirectoryParameters() {
        final String dataDir = Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath();
        return Stream.of(
                Arguments.of(
                        "no currentPhase, not installed → flip",
                        buildExtension(REPO_CODE, null, false, null,
                                Map.of(ExtensionVersionType.AVAILABLE, REVISION_A), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flip", "demo").toString()
                ),
                Arguments.of(
                        "no currentPhase, installed with different revisions → flip",
                        buildExtension(REPO_CODE, null, true, null,
                                Map.of(ExtensionVersionType.AVAILABLE, REVISION_A, ExtensionVersionType.INSTALLED, REVISION_B), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flip", "demo").toString()
                ),
                Arguments.of(
                        "currentPhase=flip, not installed → flip",
                        buildExtension(REPO_CODE, null, false, null,
                                Map.of(ExtensionVersionType.AVAILABLE, REVISION_A), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flip", "demo").toString()
                ),
                Arguments.of(
                        "currentPhase=flip, installed with different revisions → flop",
                        buildExtension(REPO_CODE, null, true, "flip",
                                Map.of(ExtensionVersionType.AVAILABLE, REVISION_A, ExtensionVersionType.INSTALLED, REVISION_B), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flop", "demo").toString()
                ),
                Arguments.of(
                        "currentPhase=flop, installed with different revisions → flip",
                        buildExtension(REPO_CODE, null, true, "flop",
                                Map.of(ExtensionVersionType.AVAILABLE, REVISION_A, ExtensionVersionType.INSTALLED, REVISION_B), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flip", "demo").toString()
                ),
                Arguments.of(
                        "currentPhase=flop, installed with same revisions → flip, never the directory in use",
                        buildExtension(REPO_CODE, null, true, "flop",
                                Map.of(ExtensionVersionType.AVAILABLE, REVISION_A, ExtensionVersionType.INSTALLED, REVISION_A), EXT_PATH),
                        Path.of(dataDir, JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                                REPO_CODE, "flip", "demo").toString()
                )
        );
    }

    @ParameterizedTest(name = "getAvailableVersionDirectory [{index}] {0}")
    @MethodSource("getAvailableVersionDirectoryParameters")
    void getAvailableVersionDirectory(final String description,
                                              final EasyExtensionModel extension,
                                              final String expectedDirectory) {
        assertEquals(expectedDirectory, easyHelper.getAvailableVersionDirectory(extension),
                "Available version directory must match expected for: " + description);
    }

    // -------------------------------------------------------------------------
    // getRepositoryDirectory
    // -------------------------------------------------------------------------

    Stream<Arguments> getRepositoryDirectoryParameters() {
        final String tmpDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();
        return Stream.of(
                Arguments.of(
                        "local-test-repository",
                        "/localtestrepository",
                        Map.of(ExtensionVersionType.AVAILABLE, REVISION_A),
                        EXT_PATH,
                        Path.of(tmpDir, EasyCoreConstants.EASY_EXTENSIONS_DIR, "localtestrepository", "demo").toString()
                )
        );
    }

    @ParameterizedTest(name = "getRepositoryDirectory [{index}] repoCode={0}")
    @MethodSource("getRepositoryDirectoryParameters")
    void getRepositoryDirectory(final String repoCode,
                                        final String repoLocation,
                                        final Map<ExtensionVersionType, String> revision,
                                        final String path,
                                        final String expectedDirectory) {
        final EasyExtensionModel extension = buildExtension(repoCode, repoLocation, false, null, revision, path);
        assertEquals(expectedDirectory, easyHelper.getRepositoryDirectory(extension),
                "Repository directory must match expected for repoCode: " + repoCode);
    }

    // -------------------------------------------------------------------------
    // isEasyExtension
    // -------------------------------------------------------------------------

    Stream<Arguments> isEasyExtensionParameters() {
        return Stream.of(
                Arguments.of("demo dir with easy.json → true",  Path.of(getLocalTestRepoPath(), "demo").toFile(), true),
                Arguments.of("root repo dir without easy.json → false", Path.of(getLocalTestRepoPath()).toFile(),  false)
        );
    }

    @ParameterizedTest(name = "isEasyExtension [{index}] {0}")
    @MethodSource("isEasyExtensionParameters")
    void isEasyExtension(final String description,
                                 final File extensionDirectory,
                                 final boolean expectedResult) {
        assertEquals(expectedResult, easyHelper.isEasyExtension(extensionDirectory),
                "isEasyExtension must return " + expectedResult + " for: " + description);
    }

    // -------------------------------------------------------------------------
    // parseEasyExtensions
    // -------------------------------------------------------------------------

    Stream<Arguments> parseEasyExtensionsParameters() {
        return Stream.of(
                Arguments.of("local-test-repository", "demo", 1)
        );
    }

    @ParameterizedTest(name = "parseEasyExtensions [{index}] repoCode={0}, expectedFirstId={1}, expectedSize={2}")
    @MethodSource("parseEasyExtensionsParameters")
    public void parseEasyExtensions(final String repoCode,
                                     final String expectedFirstExtensionId,
                                     final int expectedSize) throws EasyCoreException {
        final List<EasyRepositoryModel> repositories = repositoryGenericDao.find(
                Collections.singletonMap(EasyRepositoryModel.CODE, repoCode));
        assertNotNull(repositories, "Repository list must not be null");
        assertFalse(repositories.isEmpty(), "Repository list must not be empty");
        assertEquals(1, repositories.size(), "There must be exactly one matching repository");

        final EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repositories.getFirst();
        easyRepositoryService.getRepositoryProvider(localRepository.getItemtype())
                .getLatestFromRepository(localRepository);

        final List<EasyExtension> extensions = easyHelper.parseEasyExtensions(localRepository);
        assertNotNull(extensions, "Extension list must not be null");
        assertFalse(extensions.isEmpty(), "Extension list must not be empty");
        assertEquals(expectedSize, extensions.size(), "Extension list size must match expected");
        assertEquals(expectedFirstExtensionId, extensions.getFirst().getId(),
                "First extension ID must match expected");
    }

    // -------------------------------------------------------------------------
    // parseEasyExtension
    // -------------------------------------------------------------------------

    Stream<Arguments> parseEasyExtensionParameters() {
        return Stream.of(
                Arguments.of("demo", "demo")
        );
    }

    @ParameterizedTest(name = "parseEasyExtension [{index}] subDir={0}, expectedId={1}")
    @MethodSource("parseEasyExtensionParameters")
    public void parseEasyExtension(final String subDir, final String expectedId) throws IOException {
        final File extensionDirectory = Path.of(getLocalTestRepoPath(), subDir).toFile();
        final EasyExtension extension = easyHelper.parseEasyExtension(extensionDirectory);
        assertNotNull(extension, "Parsed extension must not be null");
        assertEquals(expectedId, extension.getId(), "Extension ID must match expected");
    }

    // -------------------------------------------------------------------------
    // parseEasyExtension — error cases
    // -------------------------------------------------------------------------

    Stream<Arguments> parseEasyExtensionErrorParameters() {
        return Stream.of(
                Arguments.of("demoerror", IOException.class)
        );
    }

    @ParameterizedTest(name = "parseEasyExtension throws [{index}] subDir={0}, expectedException={1}")
    @MethodSource("parseEasyExtensionErrorParameters")
    public void parseEasyExtensionThrows(final String subDir,
                                          final Class<? extends Exception> expectedException) {
        final File extensionDirectory = Path.of(getLocalTestRepoPath(), subDir).toFile();
        assertThrows(expectedException, () -> easyHelper.parseEasyExtension(extensionDirectory),
                "parseEasyExtension must throw " + expectedException.getSimpleName() + " for subDir: " + subDir);
    }

    // -------------------------------------------------------------------------
    // sanitize
    // -------------------------------------------------------------------------

    Stream<Arguments> sanitizeParameters() {
        return Stream.of(
                Arguments.of("local-test-repository", "localtestrepository")
        );
    }

    @ParameterizedTest(name = "sanitize [{index}] input={0}, expected={1}")
    @MethodSource("sanitizeParameters")
    public void sanitize(final String input, final String expected) {
        assertEquals(expected, easyHelper.sanitize(input),
                "sanitize result must match expected for input: " + input);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private EasyExtensionModel buildExtension(final String repoCode,
                                               final String repoLocation,
                                               final boolean installed,
                                               final String currentPhase,
                                               final Map<ExtensionVersionType, String> revision,
                                               final String path) {
        final EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode(repoCode);
        if (repoLocation != null) {
            repository.setLocation(repoLocation);
        }
        final EasyExtensionModel extension = new EasyExtensionModel();
        extension.setRepository(repository);
        extension.setInstalled(installed);
        extension.setRevision(revision);
        extension.setPath(path);
        if (currentPhase != null) {
            extension.setCurrentPhase(currentPhase);
        }
        return extension;
    }

    private String getLocalTestRepoPath() {
        final Optional<String> extensionPath = ConfigUtil.getPlatformConfig(Registry.class)
                .getExtensionInfosInBuildOrder().stream()
                .filter(extensionInfo -> EasyCoreConstants.EXTENSIONNAME.equals(extensionInfo.getName()))
                .map(ExtensionInfo::getExtensionDirectory)
                .map(File::getAbsolutePath)
                .findFirst();
        return extensionPath
                .map(s -> String.format("%s/%s", s, "resources/easycore/test/repository/providers/local/localrepository"))
                .orElse(null);
    }
}
