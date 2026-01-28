package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.helper.impl.DefaultEasyCoreHelper;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.ExtensionInfo;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@IntegrationTest
public class EasyConfigurationHelperTest extends ServicelayerBaseTest {
    @Resource
    private EasyConfigurationHelper easyConfigurationHelper;

    @Resource
    private ConfigurationService configurationService;

    @Test
    public void easyEnabled() {
        assertEquals(configurationService.getConfiguration().getBoolean("easy.enabled"), easyConfigurationHelper.easyEnabled());
    }

    @Test
    public void getRepositoryBaseDirectory() {
        assertEquals(Path.of(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath(), EasyCoreConstants.EASY_EXTENSIONS_DIR).toString(), easyConfigurationHelper.getRepositoryBaseDirectory());
    }

    @Test
    public void isExtensionSupportedWithDeployedEasyVersion() throws IOException {
        DefaultEasyCoreHelper helper = (DefaultEasyCoreHelper) easyConfigurationHelper;
        File extensionDirectory = Path.of(getLocalTestRepoPath(), "demo").toFile();
        EasyExtension extension = helper.parseEasyExtension(extensionDirectory);
        assertTrue(easyConfigurationHelper.isExtensionSupportedWithDeployedEasyVersion(extension));
    }

    private String getLocalTestRepoPath() {
        Optional<String> extensionPath = ConfigUtil.getPlatformConfig(Registry.class).getExtensionInfosInBuildOrder()
                .stream().filter(extensionInfo -> EasyCoreConstants.EXTENSIONNAME.equals(extensionInfo.getName()))
                .map(ExtensionInfo::getExtensionDirectory).map(File::getAbsolutePath).findFirst();
        return extensionPath.map(s -> String.format("%s/%s", s, "resources/easycore/test/repository/providers/local/localrepository")).orElse(null);
    }
}