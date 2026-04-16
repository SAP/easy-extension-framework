package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.helper.impl.DefaultEasyCoreHelper;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.ExtensionInfo;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
@TestInstance(Lifecycle.PER_CLASS)
class EasyConfigurationHelperTest extends ServicelayerJUnit5BaseTest {

    @Resource
    private EasyConfigurationHelper easyConfigurationHelper;

    @Resource
    private ConfigurationService configurationService;

    // -------------------------------------------------------------------------
    // Simple helper-method assertions — parameterized over expected vs actual
    // -------------------------------------------------------------------------

    /**
     * Each row: (description, expected-value supplier, actual-value supplier)
     * Suppliers are used because @Resource fields are not yet injected at class-init time.
     */
    Stream<Arguments> helperAssertionParameters() {
        return Stream.of(
                Arguments.of(
                        "easyEnabled matches configuration",
                        (Supplier<Object>) () -> configurationService.getConfiguration().getBoolean("easy.enabled"),
                        (Supplier<Object>) () -> easyConfigurationHelper.easyEnabled()
                ),
                Arguments.of(
                        "getRepositoryBaseDirectory matches platform temp dir",
                        (Supplier<Object>) () -> Path.of(
                                Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath(),
                                EasyCoreConstants.EASY_EXTENSIONS_DIR).toString(),
                        (Supplier<Object>) () -> easyConfigurationHelper.getRepositoryBaseDirectory()
                )
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("helperAssertionParameters")
    void helperReturnsExpectedValue(final String description,
                                           final Supplier<Object> expectedSupplier,
                                           final Supplier<Object> actualSupplier) {
        assertEquals(expectedSupplier.get(), actualSupplier.get(),
                "Helper result must match expected value for: " + description);
    }

    // -------------------------------------------------------------------------
    // Extension support check — parameterized over extension subdirectory names
    // -------------------------------------------------------------------------

    static Stream<Arguments> extensionSupportParameters() {
        return Stream.of(
                Arguments.of("demo")
        );
    }

    @ParameterizedTest(name = "isExtensionSupportedWithDeployedEasyVersion [{index}] extensionDir={0}")
    @MethodSource("extensionSupportParameters")
    void isExtensionSupportedWithDeployedEasyVersion(final String extensionSubDir) throws IOException {
        final DefaultEasyCoreHelper helper = (DefaultEasyCoreHelper) easyConfigurationHelper;
        final File extensionDirectory = Path.of(getLocalTestRepoPath(), extensionSubDir).toFile();
        final EasyExtension extension = helper.parseEasyExtension(extensionDirectory);
        assertTrue(easyConfigurationHelper.isExtensionSupportedWithDeployedEasyVersion(extension),
                "Extension '" + extensionSubDir + "' must be supported with the deployed Easy version");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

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