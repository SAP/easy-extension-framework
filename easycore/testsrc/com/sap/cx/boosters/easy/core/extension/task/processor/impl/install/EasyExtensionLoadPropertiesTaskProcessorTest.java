package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
@Transactional
class EasyExtensionLoadPropertiesTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadPropertiesTaskProcessorTest.class);

    private static final String CLEANUP_IMPEX = "/easycore/test/extension/task/processors/install/loadproperties/easyextensionloadpropertiestaskprocessortest-cleanup.impex";
    private static final String SETUP_IMPEX = "/easycore/test/extension/task/processors/install/loadproperties/easyextensionloadpropertiestaskprocessortest.impex";

    @Resource
    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private ModelService modelService;

    @Resource
    private ConfigurationService configurationService;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() throws Exception {
        importService.importData(new ClasspathImpExResource(CLEANUP_IMPEX, "utf-8"));
        importService.importData(new ClasspathImpExResource(SETUP_IMPEX, "utf-8"));
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(CLEANUP_IMPEX, "utf-8"));
    }

    static Stream<Arguments> processTaskParameters() {
        return Stream.of(
                Arguments.of("T00001-0", EasyExtensionTaskType.LOADPROPERTIES, EasyEventStatusType.SUCCESS, "test.demo.key", "Test Value")
        );
    }

    @ParameterizedTest(name = "processTask [{index}] eventCode={0}, expectedTaskType={1}, expectedStatus={2}, propertyKey={3}, expectedPropertyValue={4}")
    @MethodSource("processTaskParameters")
    void processTask(final String eventCode,
                            final EasyExtensionTaskType expectedTaskType,
                            final EasyEventStatusType expectedStatus,
                            final String propertyKey,
                            final String expectedPropertyValue) {
        final EasyLocalEventModel event = easyLocalEventService.getEventForCode(eventCode);
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        final EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask, "Last task must not be null");
        assertEquals(expectedTaskType, lastTask.getType(), "Last task type must match expected");
        assertNotNull(lastTask.getEndTime(), "Last task end time must not be null");
        assertEquals(expectedStatus, lastTask.getStatus(), "Last task status must match expected");
        assertTrue(configurationService.getConfiguration().containsKey(propertyKey), "Configuration must contain key: " + propertyKey);
        assertEquals(expectedPropertyValue, configurationService.getConfiguration().getString(propertyKey), "Configuration value for key '" + propertyKey + "' must match expected");
    }
}