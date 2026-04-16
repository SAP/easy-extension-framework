package com.sap.cx.boosters.easy.core.extension.task.configurer;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@IntegrationTest
@DisplayName("EasyExtensionSynchronizeWithBlobStorageTaskConfigurer Integration Tests")
class EasyExtensionSynchronizeWithBlobStorageConfigurerIntegrationTest extends AbstractTaskConfigurerIntegrationTest {

    @Resource
    private EasyExtensionTaskConfigurer easySynchronizeWithBlobStorageExtensionTaskConfigurer;

    @Resource
    private ConfigurationService configurationService;

    /** Default to a non-blob strategy so the task is disabled unless explicitly overridden per test. */
    @BeforeEach
    void setUp() {
        configurationService.getConfiguration().setProperty(
                EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY, "localFileMediaStorageStrategy");
    }

    static Stream<Arguments> exceptionScenarios() {
        return Stream.of(
                // Task disabled (non-blob strategy) — event type is irrelevant
                Arguments.of("startup (reinstall), local strategy",   "T00001-0", "local", EasyEventTypeEnum.REINSTALL_EXTENSION, true,  "localFileMediaStorageStrategy"),
                Arguments.of("reinstall, local strategy",             "T00001-0", "local", EasyEventTypeEnum.REINSTALL_EXTENSION, false, "localFileMediaStorageStrategy"),
                Arguments.of("uninstall, local strategy",             "T00001-0", null,    EasyEventTypeEnum.UNINSTALL_EXTENSION,  false, "localFileMediaStorageStrategy"),
                Arguments.of("install, local strategy",               "T00001-0", "local", EasyEventTypeEnum.INSTALL_EXTENSION,   false, "localFileMediaStorageStrategy")
        );
    }

    @ParameterizedTest(name = "configure() throws EasyExtensionTaskConfigurationException for: {0}")
    @MethodSource("exceptionScenarios")
    @DisplayName("configure() throws EasyExtensionTaskConfigurationException when task is disabled or event type is unsupported")
    void configure_unsupportedScenario_throwsConfigurationException(
            final String description,
            final String eventCode,
            final String nodeType,
            final EasyEventTypeEnum eventType,
            final boolean startup,
            final String mediaStrategy) {

        configurationService.getConfiguration().setProperty(
                EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY, mediaStrategy);

        final EasyLocalEventModel localEvent = buildLocalEvent(eventCode, nodeType, eventType, startup);

        assertThrows(EasyExtensionTaskConfigurationException.class,
                () -> easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent),
                "Expected EasyExtensionTaskConfigurationException for: " + description);
    }

    static Stream<Arguments> successScenarios() {
        return Stream.of(
                Arguments.of("reinstall, blob strategy",  "T00001-0", null, EasyEventTypeEnum.REINSTALL_EXTENSION, false),
                Arguments.of("uninstall, blob strategy",  "T00001-0", null, EasyEventTypeEnum.UNINSTALL_EXTENSION,  false),
                Arguments.of("install, blob strategy",    "T00001-0", null, EasyEventTypeEnum.INSTALL_EXTENSION,   false)
        );
    }

    @ParameterizedTest(name = "configure() returns SYNCHRONIZEWITHBLOBSTORAGE task for: {0}")
    @MethodSource("successScenarios")
    @DisplayName("configure() returns SYNCHRONIZEWITHBLOBSTORAGE task when blob storage strategy is active")
    void configure_blobStorageEnabled_returnsSynchronizeTask(
            final String description,
            final String eventCode,
            final String nodeType,
            final EasyEventTypeEnum eventType,
            final boolean startup) throws EasyExtensionTaskConfigurationException {

        configurationService.getConfiguration().setProperty(
                EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY,
                EasyCoreConstants.CLOUD_AZURE_BLOB_STORAGE_STRATEGY);

        final EasyLocalEventModel localEvent = buildLocalEvent(eventCode, nodeType, eventType, startup);

        assertEquals(EasyExtensionTaskType.SYNCHRONIZEWITHBLOBSTORAGE,
                easySynchronizeWithBlobStorageExtensionTaskConfigurer.configure(localEvent).getType(),
                "Expected SYNCHRONIZEWITHBLOBSTORAGE task type for: " + description);
    }
}
