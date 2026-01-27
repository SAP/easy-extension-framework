package com.sap.cx.boosters.easy.core.helper;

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
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyHelperTest extends ServicelayerBaseTest {

    public static final String JUNIT_BASE_INSTALLATION_DIR = String.format("%s_%s", EasyCoreConstants.BASE_INSTALLATION_DIR, "junit");

    @Resource
    private EasyHelper easyHelper;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Before
    public void setUp() throws Exception {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if (CollectionUtils.isEmpty(repositories)) {
            EasyLocalRepositoryModel localRepository = modelService.create(EasyLocalRepositoryModel.class);
            localRepository.setCode("local-test-repository");
            localRepository.setName("Local Test Repository");

            localRepository.setSourceLocation(getLocalTestRepoPath());

            modelService.save(localRepository);
        }
    }

    @Test
    public void formatVersion() {
        String repositoryVersion = "4387hvr834";
        String extensionVersion = "0.0.1";
        String version = easyHelper.formatVersion(repositoryVersion, extensionVersion);
        assertEquals("0.0.1@4387hvr834", version);
    }

    @Test
    public void formatVersionRepositoryVersionNull() {
        String extensionVersion = "0.0.1";
        String version = easyHelper.formatVersion(null, extensionVersion);
        assertEquals("0.0.1", version);
    }

    @Test
    public void formatVersionRepositoryVersionEmpty() {
        String repositoryVersion = StringUtils.EMPTY;
        String extensionVersion = "0.0.1";
        String version = easyHelper.formatVersion(repositoryVersion, extensionVersion);
        assertEquals("0.0.1", version);
    }

    @Test
    public void formatVersionAlreadyFormatted() {
        String repositoryVersion = "4387hvr834";
        String extensionVersion = "0.0.1@4387hvr834";
        String version = easyHelper.formatVersion(repositoryVersion, extensionVersion);
        assertEquals("0.0.1@4387hvr834", version);
    }

    @Test
    public void getLegacyInstallationDirectoryExtensionInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        repository.setLocation("/test");
        extension.setRepository(repository);
        extension.setInstalled(true);
        extension.setRevision(Map.of(ExtensionVersionType.INSTALLED, "4387hvr834"));
        extension.setPath("/demo");
        String installationDirectory = easyHelper.getInstallationDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "4387hvr834", "demo").toString(), installationDirectory);
    }

    @Test
    public void getInstallationDirectoryExtensionInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        repository.setLocation("/test");
        extension.setRepository(repository);
        extension.setInstalled(true);
        extension.setRevision(Map.of(ExtensionVersionType.INSTALLED, "4387hvr834"));
        extension.setPath("/demo");
        extension.setCurrentPhase("flip");
        String installationDirectory = easyHelper.getInstallationDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flip", "demo").toString(), installationDirectory);
    }

    @Test
    public void getInstallationDirectoryExtensionInstalledSameRevision() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        repository.setLocation("/test");
        extension.setRepository(repository);
        extension.setInstalled(true);
        extension.setRevision(Map.of(ExtensionVersionType.INSTALLED, "4387hvr834", ExtensionVersionType.AVAILABLE, "4387hvr834"));
        extension.setPath("/demo");
        extension.setCurrentPhase("flip");
        String installationDirectory = easyHelper.getInstallationDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flip", "demo").toString(), installationDirectory);
    }

    @Test
    public void getInstallationDirectoryExtensionNotInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        repository.setLocation("/test");
        extension.setRepository(repository);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834"));
        extension.setPath("/demo");
        String installationDirectory = easyHelper.getInstallationDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flip", "demo").toString(), installationDirectory);
    }

    @Test
    public void getAvailableVersionDirectoryNoCurrentPhaseExtensionNotInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        extension.setRepository(repository);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834"));
        extension.setPath("/demo");
        String installationDirectory = easyHelper.getAvailableVersionDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flip", "demo").toString(), installationDirectory);
    }

    @Test
    public void getAvailableVersionDirectoryNoCurrentPhaseExtensionInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        extension.setInstalled(true);
        extension.setRepository(repository);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834", ExtensionVersionType.INSTALLED, "4287hvr834"));
        extension.setPath("/demo");
        String installationDirectory = easyHelper.getAvailableVersionDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flip", "demo").toString(), installationDirectory);
    }

    @Test
    public void getAvailableVersionDirectoryCurrentPhaseFlipExtensionNotInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        extension.setRepository(repository);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834"));
        extension.setPath("/demo");
        String installationDirectory = easyHelper.getAvailableVersionDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flip", "demo").toString(), installationDirectory);
    }

    @Test
    public void getAvailableVersionDirectoryCurrentPhaseFlipExtensionInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        extension.setRepository(repository);
        extension.setInstalled(true);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834", ExtensionVersionType.INSTALLED, "4287hvr834"));
        extension.setPath("/demo");
        extension.setCurrentPhase("flip");
        String installationDirectory = easyHelper.getAvailableVersionDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flop", "demo").toString(), installationDirectory);
    }

    @Test
    public void getAvailableVersionDirectoryCurrentPhaseFlopExtensionInstalled() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        extension.setRepository(repository);
        extension.setInstalled(true);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834", ExtensionVersionType.INSTALLED, "4287hvr834"));
        extension.setPath("/demo");
        extension.setCurrentPhase("flop");
        String installationDirectory = easyHelper.getAvailableVersionDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flip", "demo").toString(), installationDirectory);
    }

    @Test
    public void getAvailableVersionDirectoryCurrentPhaseFlopExtensionInstalledWithSameRevision() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("test");
        extension.setRepository(repository);
        extension.setInstalled(true);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834", ExtensionVersionType.INSTALLED, "4387hvr834"));
        extension.setPath("/demo");
        extension.setCurrentPhase("flop");
        String installationDirectory = easyHelper.getAvailableVersionDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), JUNIT_BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR, repository.getCode(), "flop", "demo").toString(), installationDirectory);
    }

    @Test
    public void getRepositoryDirectory() {
        EasyExtensionModel extension = new EasyExtensionModel();
        EasyRepositoryModel repository = new EasyRepositoryModel();
        repository.setCode("local-test-repository");
        repository.setLocation("/localtestrepository");
        extension.setRepository(repository);
        extension.setRevision(Map.of(ExtensionVersionType.AVAILABLE, "4387hvr834"));
        extension.setPath("/demo");
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath(), EasyCoreConstants.EASY_EXTENSIONS_DIR, "localtestrepository", "demo").toString(), easyHelper.getRepositoryDirectory(extension));

    }

    @Test
    public void isEasyExtension() {
        File extensionDirectory = Path.of(getLocalTestRepoPath(), "demo").toFile();
        assertTrue(easyHelper.isEasyExtension(extensionDirectory));
    }

    @Test
    public void isEasyExtensionEasyJSONDoesNotExist() {
        File extensionDirectory = Path.of(getLocalTestRepoPath()).toFile();
        assertFalse(easyHelper.isEasyExtension(extensionDirectory));
    }

    private String getLocalTestRepoPath() {
        Optional<String> extensionPath = ConfigUtil.getPlatformConfig(Registry.class).getExtensionInfosInBuildOrder()
                .stream().filter(extensionInfo -> EasyCoreConstants.EXTENSIONNAME.equals(extensionInfo.getName()))
                .map(ExtensionInfo::getExtensionDirectory).map(File::getAbsolutePath).findFirst();
        return extensionPath.map(s -> String.format("%s/%s", s, "resources/easycore/test/repository/providers/local/localrepository")).orElse(null);
    }

    @Test
    public void parseEasyExtensions() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repositories.getFirst();
        var provider = easyRepositoryService.getRepositoryProvider(localRepository.getItemtype());
        provider.getLatestFromRepository(localRepository);
        List<EasyExtension> extensions = easyHelper.parseEasyExtensions(localRepository);
        assertNotNull(extensions);
        assertFalse(extensions.isEmpty());
        assertEquals(1, extensions.size());
        assertEquals("demo", extensions.getFirst().getId());
    }

    @Test
    public void parseEasyExtension() throws IOException {
        File extensionDirectory = Path.of(getLocalTestRepoPath(), "demo").toFile();
        EasyExtension extension = easyHelper.parseEasyExtension(extensionDirectory);
        assertNotNull(extension);
        assertEquals("demo", extension.getId());
    }

    @Test
    public void parseEasyExtensionDemoError() {
        File extensionDirectory = Path.of(getLocalTestRepoPath(), "demoerror").toFile();
        assertThrows(IOException.class, () -> easyHelper.parseEasyExtension(extensionDirectory));
    }

    @Test
    public void sanitize() {
        assertEquals("localtestrepository", easyHelper.sanitize("local-test-repository"));
    }

    @After
    public void tearDown() {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if (CollectionUtils.isNotEmpty(repositories)) {
            modelService.removeAll(repositories);
        }
    }
}
