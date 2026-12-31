package com.sap.cx.boosters.easy.core.event.validation;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.validation.impl.EasyExtensionHashValidator;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.provider.impl.EasyGitRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import jakarta.validation.ValidationException;
import org.apache.commons.io.FileUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyExtensionHashValidator Tests")
class EasyExtensionEventValidatorTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEventValidatorTest.class);

    private static final String TEMP_DIRECTORY_PATH = FileUtils.getTempDirectory().getAbsolutePath();
    private static final String TEST_REPO_LOCATION  = "/test-repository";
    private static final String EXTENSION_ID        = "demo";
    private static final String INSTALL_DIR_PATH    = FileUtils.getTempDirectory().getAbsolutePath() + "/easyExtensionInstallationDirectory";

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Mock
    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    private EasyExtensionHashValidator validator;

    @BeforeEach
    void setUp() {
        validator = new EasyExtensionHashValidator();
        validator.setEasyCoreHelper(easyCoreHelper);
        validator.setEasyRepositoryService(easyRepositoryService);
        validator.setEasyExtensionGenericDao(easyExtensionGenericDao);
    }

    @AfterEach
    void tearDown() {
        final File testRepoDir = getTestRepoDirectory();
        if (testRepoDir.exists()) {
            LOG.info("test repository directory deleted? {}", testRepoDir.delete());
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private File getTestRepoDirectory() {
        return Path.of(TEMP_DIRECTORY_PATH, TEST_REPO_LOCATION).toFile();
    }

    /**
     * Builds a fully stubbed event+repository+extension mock that passes all
     * guards up to and including "repository is checked out".
     */
    private EventSetup buildCheckedOutEventSetup(final EasyEventTypeEnum eventType) throws IOException {
        final EasyEventModel event          = mock(EasyEventModel.class);
        final EasyGitRepositoryModel repo   = mock(EasyGitRepositoryModel.class);
        final EasyExtensionModel extension  = mock(EasyExtensionModel.class);
        final EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);

        doReturn(true).when(easyCoreHelper).easyEnabled();
        doReturn(repo).when(event).getRepository();
        doReturn(eventType).when(event).getType();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repo).getItemtype();
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        lenient().doReturn(extension).when(event).getExtension();

        // checkout-status guard (INSTALL_EXTENSION only): repo must appear checked out
        if (eventType == EasyEventTypeEnum.INSTALL_EXTENSION) {
            doReturn(TEST_REPO_LOCATION).when(repo).getLocation();
            doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        }

        final File repoDir = getTestRepoDirectory();
        if (!repoDir.exists()) {
            Files.createDirectories(repoDir.toPath());
        }

        return new EventSetup(event, repo, extension, provider);
    }

    /** Simple value-object to carry the mocks created by {@link #buildCheckedOutEventSetup}. */
    private record EventSetup(
            EasyEventModel event,
            EasyGitRepositoryModel repo,
            EasyExtensionModel extension,
            EasyRepositoryProvider<EasyGitRepositoryModel> provider) {}

    // =========================================================================
    // validate() — null / disabled guards
    // =========================================================================

    @Test
    @DisplayName("validate(null) throws IllegalArgumentException")
    void validateNullEvent() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate(null));
    }

    @Test
    @DisplayName("validate() throws ValidationException when Easy is disabled")
    void validateEasyDisabled() {
        final EasyEventModel event = mock(EasyEventModel.class);
        doReturn(false).when(easyCoreHelper).easyEnabled();
        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    // =========================================================================
    // Repository hash validation layer
    // =========================================================================

    @Test
    @DisplayName("validate() throws UnsupportedOperationException for unknown repository type")
    void validateUnsupportedRepositoryType() {
        final EasyEventModel event = mock(EasyEventModel.class);
        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        doReturn(repository).when(event).getRepository();
        doReturn("UnknownRepositoryType").when(repository).getItemtype();
        doThrow(UnsupportedOperationException.class)
                .when(easyRepositoryService).getRepositoryProvider("UnknownRepositoryType");

        assertThrows(UnsupportedOperationException.class, () -> validator.validate(event));
    }

    @Test
    @DisplayName("validate() throws ValidationException when repository hash is invalid")
    void validateInvalidRepositoryHash() {
        final EasyEventModel event = mock(EasyEventModel.class);
        final EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);

        doReturn(true).when(easyCoreHelper).easyEnabled();
        doReturn(repository).when(event).getRepository();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doThrow(new ValidationException("invalid repository hash")).when(provider).validateRepositoryHash(repository);

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    // =========================================================================
    // Repository checkout status validation layer (INSTALL_EXTENSION only)
    // =========================================================================

    @Test
    @DisplayName("validate() throws ValidationException when repository is not checked out for INSTALL_EXTENSION")
    void validateRepositoryNotCheckedOutForInstallation() throws IOException {
        final EasyEventModel event          = mock(EasyEventModel.class);
        final EasyGitRepositoryModel repo   = mock(EasyGitRepositoryModel.class);
        final EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);

        doReturn(true).when(easyCoreHelper).easyEnabled();
        doReturn(repo).when(event).getRepository();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doReturn(TEST_REPO_LOCATION).when(repo).getLocation();
        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repo).getItemtype();
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);

        // Ensure the repository directory does NOT exist
        Files.deleteIfExists(getTestRepoDirectory().toPath());

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    // =========================================================================
    // Prerequisites validation layer — INSTALL_EXTENSION
    // =========================================================================

    @Test
    @DisplayName("validate() throws ValidationException when Easy version is incompatible for INSTALL_EXTENSION")
    void validateIncompatibleEasyVersionForInstallation() throws IOException {
        final EventSetup s = buildCheckedOutEventSetup(EasyEventTypeEnum.INSTALL_EXTENSION);
        doReturn(false).when(easyCoreHelper).isSupportedEasyVersion(any());

        assertThrows(ValidationException.class, () -> validator.validate(s.event()));
    }

    @ParameterizedTest(name = "EASY dependency ''{0}'' not installed → ValidationException")
    @ValueSource(strings = {
            "com.sap.cx.boosters:dependency",   // fully-qualified groupId:artifactId format
            "dependency"                         // short id-only format
    })
    @DisplayName("validate() throws ValidationException when required EASY dependency is not installed (both formats)")
    void validateEasyDependencyNotInstalled(final String dependencyRef) throws IOException {
        final EventSetup s = buildCheckedOutEventSetup(EasyEventTypeEnum.INSTALL_EXTENSION);
        doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());
        doReturn(Map.of(ExtensionDependencyType.EASY, Set.of(dependencyRef))).when(s.extension()).getRequires();
        doReturn(Collections.emptyList()).when(easyExtensionGenericDao).find(anyMap());
        // It is known, but not installed
        final Map<String, Object> known = dependencyRef.contains(":") ? Map.of(EasyExtensionModel.GROUPID, "com.sap.cx.boosters", EasyExtensionModel.ID, "dependency")
                : Map.of(EasyExtensionModel.ID, "dependency");
        lenient().doReturn(List.of(mock(EasyExtensionModel.class))).when(easyExtensionGenericDao).find(known);

        final String message = assertThrows(ValidationException.class, () -> validator.validate(s.event())).getMessage();
        assertEquals("Required Easy extension '" + dependencyRef + "' is not installed. Please install it first.", message);
    }

    @Test
    @DisplayName("validate() throws ValidationException when required COMMERCE extension is not deployed")
    void validateCommerceExtensionNotInstalled() throws IOException {
        try (MockedStatic<Registry> registryMock = mockStatic(Registry.class)) {
            final Tenant tenant = mock(Tenant.class);
            registryMock.when(Registry::getCurrentTenant).thenReturn(tenant);
            doReturn(List.of("platform", "existing")).when(tenant).getTenantSpecificExtensionNames();

            final EventSetup s = buildCheckedOutEventSetup(EasyEventTypeEnum.INSTALL_EXTENSION);
            doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());
            doReturn(Map.of(ExtensionDependencyType.COMMERCE, Set.of("someextension")))
                    .when(s.extension()).getRequires();

            assertThrows(ValidationException.class, () -> validator.validate(s.event()));
        }
    }

    @Test
    @DisplayName("validate() passes when required COMMERCE extension IS deployed")
    void validateCommerceExtensionInstalled() throws IOException {
        try (MockedStatic<Registry> registryMock = mockStatic(Registry.class)) {
            final Tenant tenant = mock(Tenant.class);
            registryMock.when(Registry::getCurrentTenant).thenReturn(tenant);
            doReturn(List.of("platform", "existing", "someextension"))
                    .when(tenant).getTenantSpecificExtensionNames();

            final EventSetup s = buildCheckedOutEventSetup(EasyEventTypeEnum.INSTALL_EXTENSION);
            doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());
            doReturn(Map.of(ExtensionDependencyType.COMMERCE, Set.of("someextension")))
                    .when(s.extension()).getRequires();
            // hash check must be disabled so we don't need the installation directory
            doReturn(false).when(easyCoreHelper).isEasyExtensionCheckHashEnabled();

            assertDoesNotThrow(() -> validator.validate(s.event()));
        }
    }

    // =========================================================================
    // Prerequisites validation layer — UNINSTALL_EXTENSION
    // =========================================================================

    @ParameterizedTest
    @ValueSource(strings = {"com.sap.cx.boosters:demo", "demo"})
    @DisplayName("validate() throws ValidationException when a dependent EASY extension is still installed on UNINSTALL (both formats)")
    void validateDependentExtensionInstalledOnUninstall(final String dependencyRef) {
        final EasyEventModel event         = mock(EasyEventModel.class);
        final EasyGitRepositoryModel repo  = mock(EasyGitRepositoryModel.class);
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        final EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);

        doReturn(true).when(easyCoreHelper).easyEnabled();
        doReturn(repo).when(event).getRepository();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
        doReturn(extension).when(event).getExtension();
        lenient().doReturn("com.sap.cx.boosters").when(extension).getGroupId();
        doReturn(EXTENSION_ID).when(extension).getId();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repo).getItemtype();
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repo);

        final EasyExtensionModel dependent = mock(EasyExtensionModel.class);
        doReturn(Map.of(ExtensionDependencyType.EASY, Set.of(dependencyRef)))
                .when(dependent).getRequires();
        doReturn(List.of(dependent))
                .when(easyExtensionGenericDao).find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE));

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    // =========================================================================
    // Hash validation layer — REINSTALL / UNINSTALL (parameterized)
    // =========================================================================

    static Stream<Arguments> hashValidationEventTypes() {
        return Stream.of(
                Arguments.of(EasyEventTypeEnum.REINSTALL_EXTENSION,
                        "validate() throws ValidationException when extension hash is tampered on REINSTALL_EXTENSION"),
                Arguments.of(EasyEventTypeEnum.UNINSTALL_EXTENSION,
                        "validate() throws ValidationException when extension hash is tampered on UNINSTALL_EXTENSION")
        );
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("hashValidationEventTypes")
    @DisplayName("validate() throws ValidationException when stored and calculated extension hashes differ (REINSTALL / UNINSTALL)")
    void validateTamperedExtensionHash(final EasyEventTypeEnum eventType,
                                              final String description) throws Exception {
        final EventSetup s = buildCheckedOutEventSetup(eventType);

        // Ensure the installa directory exists
        final File installDir = new File(INSTALL_DIR_PATH);
        if (!installDir.exists()) {
            Files.createDirectories(installDir.toPath());
        }

        doReturn(INSTALL_DIR_PATH).when(easyCoreHelper).getInstallationDirectory(s.event());
        doReturn(true).when(easyCoreHelper).isEasyExtensionCheckHashEnabled();
        doReturn("calculatedHash_DIFFERENT").when(easyCoreHelper).getHashForDirectory(INSTALL_DIR_PATH);
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "storedHash_ORIGINAL"))
                .when(s.extension()).getHash();

        // For UNINSTALL we also need to pass the dependents check
        if (eventType == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            doReturn(Collections.emptyList())
                    .when(easyExtensionGenericDao).find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE));
        }

        assertThrows(ValidationException.class, () -> validator.validate(s.event()));
    }

    @ParameterizedTest(name = "validate() passes when hash check is disabled for {0}")
    @EnumSource(value = EasyEventTypeEnum.class,
                names = {"REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    @DisplayName("validate() does not throw when isEasyExtensionCheckHashEnabled() returns false")
    void validateHashCheckDisabledPassesForReinstallAndUninstall(
            final EasyEventTypeEnum eventType) throws IOException {
        final EventSetup s = buildCheckedOutEventSetup(eventType);
        doReturn(false).when(easyCoreHelper).isEasyExtensionCheckHashEnabled();

        // For UNINSTALL pass the dependents check
        if (eventType == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            doReturn(Collections.emptyList())
                    .when(easyExtensionGenericDao).find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE));
        }

        assertDoesNotThrow(() -> validator.validate(s.event()));
    }

    @ParameterizedTest(name = "validate() passes when hashes match for {0}")
    @MethodSource("hashValidationEventTypes")
    @DisplayName("validate() does not throw when stored and calculated extension hashes match")
    void validateMatchingHashesPass(final EasyEventTypeEnum eventType,
                                           final String ignored) throws Exception {
        final EventSetup s = buildCheckedOutEventSetup(eventType);

        final File installDir = new File(INSTALL_DIR_PATH);
        if (!installDir.exists()) {
            Files.createDirectories(installDir.toPath());
        }

        doReturn(INSTALL_DIR_PATH).when(easyCoreHelper).getInstallationDirectory(s.event());
        doReturn(true).when(easyCoreHelper).isEasyExtensionCheckHashEnabled();

        final String matchingHash = "sameHash_abc123";
        doReturn(matchingHash).when(easyCoreHelper).getHashForDirectory(INSTALL_DIR_PATH);
        doReturn(Map.of(ExtensionVersionType.INSTALLED, matchingHash)).when(s.extension()).getHash();

        // For UNINSTALL pass the dependents check
        if (eventType == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            doReturn(Collections.emptyList())
                    .when(easyExtensionGenericDao).find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE));
        }

        assertDoesNotThrow(() -> validator.validate(s.event()));
    }
}

