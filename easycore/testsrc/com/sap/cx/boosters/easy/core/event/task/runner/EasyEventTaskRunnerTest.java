package com.sap.cx.boosters.easy.core.event.task.runner;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskRunner;
import de.hybris.platform.task.TaskService;
import de.hybris.platform.testframework.Transactional;
import de.hybris.platform.util.Utilities;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@IntegrationTest
@Transactional
@DisplayName("EasyEventTaskRunner Integration Tests")
class EasyEventTaskRunnerTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEventTaskRunnerTest.class);

    private static final String SETUP_IMPEX    = "/easycore/test/event/task/runner/easycore-easyeventtaskrunner-integration-test.impex";
    private static final String TEARDOWN_IMPEX = "/easycore/test/event/task/runner/easycore-easyeventtaskrunner-integration-test-cleanup.impex";

    /** Event code whose extension processes successfully (<code>Init.groovy</code> succeeds). */
    private static final String EVENT_CODE_SUCCESS = "000020JD";

    /** Event code whose extension has a failing <code>Init.groovy</code> (error). */
    private static final String EVENT_CODE_ERROR   = "000020JE";

    @Resource
    private TaskRunner<TaskModel> easyEventTaskRunner;

    @Resource
    private ModelService modelService;

    @Resource
    private TaskService taskService;

    @Resource
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Resource
    private ImportService importService;

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @BeforeEach
    void setUp() {
        final File testRepoDir = new File(
                Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath()
                + "/easy-test-repository");
        if (!testRepoDir.exists()) {
            LOG.info("Creation status for repo directory: {}", testRepoDir.mkdirs());
        }
        importService.importData(new ClasspathImpExResource(SETUP_IMPEX, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(TEARDOWN_IMPEX, "utf-8"));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private EasyEventModel loadSingleEvent(final String eventCode) {
        final List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, eventCode));
        assertNotNull(events, "Event list must not be null for code: " + eventCode);
        assertFalse(events.isEmpty(), "No event found for code: " + eventCode);
        assertEquals(1, events.size(), "Expected exactly one event for code: " + eventCode);
        final EasyEventModel event = events.getFirst();
        assertNotNull(event, "Event must not be null for code: " + eventCode);
        return event;
    }

    private TaskModel buildTask(final EasyEventModel event) {
        final TaskModel task = modelService.create(TaskModel.class);
        task.setContextItem(event);
        task.setExecutionDate(new Date());
        return task;
    }

    // -------------------------------------------------------------------------
    // run() — parameterized over (eventCode, expectedStatus, description)
    // -------------------------------------------------------------------------

    static Stream<Arguments> runScenarios() {
        return Stream.of(
                Arguments.of(EVENT_CODE_SUCCESS, EasyEventStatusType.SUCCESS,
                        "run() with valid extension sets event status to SUCCESS"),
                Arguments.of(EVENT_CODE_ERROR,   EasyEventStatusType.FAILED,
                        "run() with failing extension sets event status to FAILED")
        );
    }

    @ParameterizedTest(name = "{2}")
    @MethodSource("runScenarios")
    @DisplayName("run() processes the event and updates event status accordingly")
    void run(final String eventCode,
                    final EasyEventStatusType expectedStatus,
                    final String description) throws EasyCoreException {
        final EasyEventModel easyEvent = loadSingleEvent(eventCode);
        easyRepositoryService.updateRepository(easyEvent.getRepository(), null, true);

        easyEventTaskRunner.run(taskService, buildTask(easyEvent));

        modelService.refresh(easyEvent);
        assertEquals(expectedStatus, easyEvent.getStatus(),
                "Expected event status " + expectedStatus + " for event code: " + eventCode);
    }

    @Test
    @DisplayName("run() with valid extension marks the extension as installed after SUCCESS")
    void runSetsExtensionInstalledOnSuccess() throws EasyCoreException {
        final EasyEventModel easyEvent = loadSingleEvent(EVENT_CODE_SUCCESS);
        easyRepositoryService.updateRepository(easyEvent.getRepository(), null, true);

        easyEventTaskRunner.run(taskService, buildTask(easyEvent));

        modelService.refresh(easyEvent);
        assertEquals(EasyEventStatusType.SUCCESS, easyEvent.getStatus());
        assertTrue(easyEvent.getExtension().getInstalled(),
                "Extension must be marked as installed after a successful run");
    }

    // -------------------------------------------------------------------------
    // handleError()
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("handleError() does not throw and leaves extension in non-installed state")
    void handleError() {
        final EasyEventModel easyEvent = loadSingleEvent(EVENT_CODE_SUCCESS);

        easyEventTaskRunner.handleError(taskService, buildTask(easyEvent),
                new IllegalStateException("Test Exception"));

        // handleError only logs — extension was never installed, must still be false
        assertFalse(easyEvent.getExtension().getInstalled(),
                "Extension must not be installed after handleError");
    }

    @Test
    @DisplayName("handleError() does not throw even with a null cause")
    void handleErrorWithNullCause() {
        final EasyEventModel easyEvent = loadSingleEvent(EVENT_CODE_SUCCESS);

        assertDoesNotThrow(() ->
                easyEventTaskRunner.handleError(taskService, buildTask(easyEvent), null));
    }
}

