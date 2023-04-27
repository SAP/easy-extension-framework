package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.impl.DefaultEasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.ExtensionInfo;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.configuration.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import javax.annotation.Resource;
import java.io.File;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.initMocks;

@IntegrationTest
public class EasyCoreHelperTest extends ServicelayerBaseTest {
    @Resource
    private EasyCoreHelper easyCoreHelper;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Resource
    private ConfigurationService configurationService;

    @Before
    public void setUp() throws Exception {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if(CollectionUtils.isEmpty(repositories)) {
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
        String version = easyCoreHelper.formatVersion(repositoryVersion, extensionVersion);
        assertEquals("0.0.1@4387hvr834", version);
    }

    @Test
    public void formatVersionRepositoryVersionNull() {
        String extensionVersion = "0.0.1";
        String version = easyCoreHelper.formatVersion(null, extensionVersion);
        assertEquals("0.0.1", version);
    }

    @Test
    public void formatVersionRepositoryVersionEmpty() {
        String repositoryVersion = StringUtils.EMPTY;
        String extensionVersion = "0.0.1";
        String version = easyCoreHelper.formatVersion(repositoryVersion, extensionVersion);
        assertEquals("0.0.1", version);
    }

    @Test
    public void formatVersionAlreadyFormatted() {
        String repositoryVersion = "4387hvr834";
        String extensionVersion = "0.0.1@4387hvr834";
        String version = easyCoreHelper.formatVersion(repositoryVersion, extensionVersion);
        assertEquals("0.0.1@4387hvr834", version);
    }

    @Test
    public void getInstallationDirectoryExtensionInstalled() {
        EasyExtension extension = EasyExtension.instance().withRepoCode("test").withInstalledVersion("0.0.1@4387hvr834").withPath("/demo");
        String installationDirectory = easyCoreHelper.getInstallationDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), EasyCoreConstants.BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,extension.getRepoCode(),"4387hvr834", "demo").toString(), installationDirectory);
    }

    @Test
    public void getInstallationDirectoryExtensionNotInstalled() {
        EasyExtension extension = EasyExtension.instance().withRepoCode("test").withAvailableVersion("0.0.1@4387hvr834").withPath("/demo");
        String installationDirectory = easyCoreHelper.getInstallationDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), EasyCoreConstants.BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,extension.getRepoCode(),"4387hvr834", "demo").toString(), installationDirectory);
    }

    @Test
    public void getAvailableVersionDirectory() {
        EasyExtension extension = EasyExtension.instance().withRepoCode("test").withAvailableVersion("0.0.1@4387hvr834").withPath("/demo");
        String installationDirectory = easyCoreHelper.getAvailableVersionDirectory(extension);
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath(), EasyCoreConstants.BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,extension.getRepoCode(),"4387hvr834", "demo").toString(), installationDirectory);
    }

    @Test
    public void getRepositoryBaseDirectory(){
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath(), EasyCoreConstants.EASY_EXTENSIONS_DIR).toString(), easyCoreHelper.getRepositoryBaseDirectory());
    }

    @Test
    public void getRepositoryDirectory() {
        EasyExtension extension = EasyExtension.instance().withRepoCode("local-test-repository").withAvailableVersion("0.0.1@4387hvr834").withPath("/demo");
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath(), EasyCoreConstants.EASY_EXTENSIONS_DIR, "localtestrepository", "demo").toString(), easyCoreHelper.getRepositoryDirectory(extension));

    }

    @Test
    public void isEasyExtension() {
        File extensionDirectory = Path.of(getLocalTestRepoPath(), "demo").toFile();
        assertTrue(easyCoreHelper.isEasyExtension(extensionDirectory));
    }

    @Test
    public void isEasyExtensionEasyJSONDoesNotExist() {
        File extensionDirectory = Path.of(getLocalTestRepoPath()).toFile();
        assertFalse(easyCoreHelper.isEasyExtension(extensionDirectory));
    }

    private static String getLocalTestRepoPath() {
        Optional<String> extensionPath = ConfigUtil.getPlatformConfig(Registry.class).getExtensionInfosInBuildOrder()
                .stream().filter(extensionInfo -> EasyCoreConstants.EXTENSIONNAME.equals(extensionInfo.getName()))
                .map(ExtensionInfo::getExtensionDirectory).map(File::getAbsolutePath).findFirst();
        return String.format("%s/%s", extensionPath.get(), "resources/easycore/test/repository/providers/local/localrepository");
    }

    @Test
    public void parseEasyExtensions() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repositories.get(0);
        easyRepositoryService.updateRepository("local-test-repository", true);
        List<EasyExtension> extensions = easyCoreHelper.parseEasyExtensions(localRepository);
        assertNotNull(extensions);
        assertFalse(extensions.isEmpty());
        assertEquals(1, extensions.size());
        assertEquals("demo", extensions.get(0).getId());
    }

    @Test
    public void parseEasyExtension() {
        File extensionDirectory = Path.of(getLocalTestRepoPath(), "demo").toFile();
        EasyExtension extension = easyCoreHelper.parseEasyExtension(extensionDirectory);
        assertNotNull(extension);
        assertEquals("demo", extension.getId());
    }

    @Test
    public void isExtensionSupportedWithDeployedEasyVersion() {
        assertTrue(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(Path.of(getLocalTestRepoPath(), "demo").toString()));
    }

    @Test
    public void easyEnabled() {
        assertEquals(configurationService.getConfiguration().getBoolean("easy.enabled"), easyCoreHelper.easyEnabled());
    }

    @Test
    public void sanitize() {
        assertEquals("localtestrepository", easyCoreHelper.sanitize("local-test-repository"));
    }

    @After
    public void tearDown(){
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if(CollectionUtils.isNotEmpty(repositories)){
            modelService.removeAll(repositories);
        }
    }
}