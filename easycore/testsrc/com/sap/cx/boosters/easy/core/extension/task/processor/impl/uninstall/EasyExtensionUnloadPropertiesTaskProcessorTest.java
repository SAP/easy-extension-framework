package com.sap.cx.boosters.easy.core.extension.task.processor.impl.uninstall;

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
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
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

@IntegrationTest
@Transactional
@TestMethodOrder(OrderAnnotation.class)
class EasyExtensionUnloadPropertiesTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionUnloadPropertiesTaskProcessorTest.class);

    private static final String CLEANUP_IMPEX = "/easycore/test/extension/task/processors/uninstall/unloadproperties/easyextensionunloadpropertiestaskprocessortest-cleanup.impex";
    private static final String SETUP_IMPEX = "/easycore/test/extension/task/processors/uninstall/unloadproperties/easyextensionunloadpropertiestaskprocessortest.impex";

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

    /**
     * Parameters for the load-properties step (runs first):
     * eventCode, expectedTaskType, expectedStatus, propertyKey, expectedValueBeforeTask, expectedValueAfterTask
     */
    static Stream<Arguments> loadPropertiesParameters() {
        return Stream.of(
                Arguments.of("T00001-0", EasyExtensionTaskType.LOADPROPERTIES, EasyEventStatusType.SUCCESS,
                        "test.demo.key", "default", "Test Value")
        );
    }

    /**
     * Parameters for the unload-properties step (runs second):
     * eventCode, expectedTaskType, expectedStatus, propertyKey, expectedValueBeforeTask, expectedValueAfterTask
     */
    static Stream<Arguments> unloadPropertiesParameters() {
        return Stream.of(
                Arguments.of("T00002-0", EasyExtensionTaskType.UNLOADPROPERTIES, EasyEventStatusType.SUCCESS,
                        "test.demo.key", "Test Value", "default")
        );
    }

    @Order(1)
    @ParameterizedTest(name = "loadProperties [{index}] eventCode={0}, expectedTaskType={1}, expectedStatus={2}, propertyKey={3}, valueBefore={4}, valueAfter={5}")
    @MethodSource("loadPropertiesParameters")
    void loadProperties(final String eventCode,
                               final EasyExtensionTaskType expectedTaskType,
                               final EasyEventStatusType expectedStatus,
                               final String propertyKey,
                               final String expectedValueBefore,
                               final String expectedValueAfter) {
        processEventAndAssert(eventCode, expectedTaskType, expectedStatus, propertyKey, expectedValueBefore, expectedValueAfter);
    }

    @Order(2)
    @ParameterizedTest(name = "unloadProperties [{index}] eventCode={0}, expectedTaskType={1}, expectedStatus={2}, propertyKey={3}, valueBefore={4}, valueAfter={5}")
    @MethodSource("unloadPropertiesParameters")
    void unloadProperties(final String eventCode,
                                 final EasyExtensionTaskType expectedTaskType,
                                 final EasyEventStatusType expectedStatus,
                                 final String propertyKey,
                                 final String expectedValueBefore,
                                 final String expectedValueAfter) {
        // Ensure the property is preloaded (load task must run before unload task)
        final EasyLocalEventModel loadEvent = easyLocalEventService.getEventForCode("T00001-0");
        loadEvent.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));

        processEventAndAssert(eventCode, expectedTaskType, expectedStatus, propertyKey, expectedValueBefore, expectedValueAfter);
    }

    private void processEventAndAssert(final String eventCode,
                                       final EasyExtensionTaskType expectedTaskType,
                                       final EasyEventStatusType expectedStatus,
                                       final String propertyKey,
                                       final String expectedValueBefore,
                                       final String expectedValueAfter) {
        assertEquals(expectedValueBefore, configurationService.getConfiguration().getString(propertyKey),
                "Property '" + propertyKey + "' must equal '" + expectedValueBefore + "' before task processing");
        final EasyLocalEventModel event = easyLocalEventService.getEventForCode(eventCode);
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        final EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask, "Last task must not be null");
        assertEquals(expectedTaskType, lastTask.getType(), "Last task type must match expected");
        assertNotNull(lastTask.getEndTime(), "Last task end time must not be null");
        assertEquals(expectedStatus, lastTask.getStatus(), "Last task status must match expected");
        assertEquals(expectedValueAfter, configurationService.getConfiguration().getString(propertyKey),
                "Property '" + propertyKey + "' must equal '" + expectedValueAfter + "' after task processing");
    }
}