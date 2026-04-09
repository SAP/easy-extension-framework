package com.sap.cx.boosters.easy.core.event.validation;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.validation.impl.EasyExtensionHashValidator;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.provider.impl.EasyGitRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.io.FileUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyExtensionEventValidatorTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEventValidatorTest.class);

    private static final String TEMP_DIRECTORY_PATH = FileUtils.getTempDirectory().getAbsolutePath();

    @InjectMocks
    private EasyEventValidator validator;

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Mock
    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    @Mock
    private EasyExtensionService easyExtensionService;

    @BeforeClass
    public static void setUpBeforeClass() {
        Tenant tenant;
        try (MockedStatic<Registry> registryStaticMock = mockStatic(Registry.class)) {
            tenant = mock(Tenant.class);
            registryStaticMock.when(Registry::getCurrentTenant).thenReturn(tenant);
        }
        doReturn(List.of("platform", "existing")).when(tenant).getTenantSpecificExtensionNames();
    }

    @Before
    public void setUp() throws Exception {
        validator = new EasyExtensionHashValidator();
        openMocks(this).close();
    }

    @Test
    public void validateNullEvent() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate(null));
    }

    @Test
    public void validateEasyDisabled() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(false).when(easyCoreHelper).easyEnabled();
        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateUnsupportedRepositoryType() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("UnknownRepositoryType").when(repository).getItemtype();
        doThrow(UnsupportedOperationException.class).when(easyRepositoryService).getRepositoryProvider("UnknownRepositoryType");

        assertThrows(UnsupportedOperationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateInvalidRepositoryHash() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doThrow(new ValidationException("invalid repository hash")).when(provider).validateRepositoryHash(repository);

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateRepositoryNotCheckedOutForInstallation() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        File repositoryDirectory = this.getDirectory(repository.getLocation());
        LOG.info("Deleted repository directory if exists? {}", Files.deleteIfExists(repositoryDirectory.toPath()));

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateIncompatibleEasyVersionForInstallation() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);


        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }

        doReturn(false).when(easyCoreHelper).isSupportedEasyVersion(any());

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validatePrerequisitesForInstallation_DependentEasyExtensionNotInstalledFull() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();

        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }
        doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());
        doReturn(Map.of(ExtensionDependencyType.EASY, Set.of("com.sap.cx.boosters:dependency"))).when(extension).getRequires();

        doReturn(Collections.emptyList()).when(easyExtensionGenericDao).find(anyMap());

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validatePrerequisitesForInstallation_DependentEasyExtensionNotInstalled() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();

        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }
        doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());
        doReturn(Map.of(ExtensionDependencyType.EASY, Set.of("dependency"))).when(extension).getRequires();

        doReturn(Collections.emptyList()).when(easyExtensionGenericDao).find(anyMap());

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validatePrerequisitesForUnInstallation_DependencyInstalled() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn("com.sap.cx.boosters").when(extension).getGroupId();
        doReturn("demo").when(extension).getId();

        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        EasyExtensionModel dependent = mock(EasyExtensionModel.class);
        doReturn(Map.of(ExtensionDependencyType.EASY, Set.of("com.sap.cx.boosters:demo"))).when(dependent).getRequires();
        doReturn("com.sap.cx.boosters").when(dependent).getGroupId();
        doReturn("dependent").when(dependent).getId();

        doReturn(List.of(dependent)).when(easyExtensionGenericDao).find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE));

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validatePrerequisitesForInstallation_DependentCommerceExtensionNotInstalled() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();

        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }
        doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());
        doReturn(Map.of(ExtensionDependencyType.COMMERCE, Set.of("someextension"))).when(extension).getRequires();

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateHashForReInstallation() throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("test-repository").when(repository).getCode();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn("demo").when(extension).getId();

        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }
        doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());

        EasyExtension easyExtensionData = mock(EasyExtension.class);

        String easyExtensionInstallationDirectoryPath = TEMP_DIRECTORY_PATH + "/easyExtensionInstallationDirectory";
        File easyExtensionInstallationDirectory = this.getDirectory(easyExtensionInstallationDirectoryPath);
        if (!easyExtensionInstallationDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(easyExtensionInstallationDirectory.toPath()));
        }
        doReturn(easyExtensionData).when(easyExtensionService).getExtensionByRepositoryCodeAndExtensionId("test-repository", "demo");
        doReturn(easyExtensionInstallationDirectoryPath).when(easyCoreHelper).getInstallationDirectory(extension);
        doReturn(true).when(easyCoreHelper).isEasyExtensionCheckHashEnabled();
        doReturn("j9u8yh8ug87g8h7t8tiyh8").when(easyCoreHelper).getHashForDirectory(easyExtensionInstallationDirectoryPath);
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "hy7f6r56df5rf6yr")).when(extension).getHash();
        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateHashForUnInstallation() throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("test-repository").when(repository).getCode();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn("demo").when(extension).getId();

        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        doReturn(TEMP_DIRECTORY_PATH).when(easyCoreHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }
        doReturn(true).when(easyCoreHelper).isSupportedEasyVersion(any());

        EasyExtension easyExtensionData = mock(EasyExtension.class);

        String easyExtensionInstallationDirectoryPath = TEMP_DIRECTORY_PATH + "/easyExtensionInstallationDirectory";
        File easyExtensionInstallationDirectory = this.getDirectory(easyExtensionInstallationDirectoryPath);
        if (!easyExtensionInstallationDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(easyExtensionInstallationDirectory.toPath()));
        }
        doReturn(easyExtensionData).when(easyExtensionService).getExtensionByRepositoryCodeAndExtensionId("test-repository", "demo");
        doReturn(easyExtensionInstallationDirectoryPath).when(easyCoreHelper).getInstallationDirectory(extension);
        doReturn(true).when(easyCoreHelper).isEasyExtensionCheckHashEnabled();
        doReturn("j9u8yh8ug87g8h7t8tiyh8").when(easyCoreHelper).getHashForDirectory(easyExtensionInstallationDirectoryPath);
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "hy7f6r56df5rf6yr")).when(extension).getHash();
        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    private File getDirectory(String location) {
        return Path.of(TEMP_DIRECTORY_PATH, location).toFile();
    }

    @After
    public void tearDown() {
        File someBaseDirectory = this.getDirectory("test-repository");
        if (someBaseDirectory.exists()) {
            LOG.info("test repository directory deleted? {}", someBaseDirectory.delete());
        }
    }

}
