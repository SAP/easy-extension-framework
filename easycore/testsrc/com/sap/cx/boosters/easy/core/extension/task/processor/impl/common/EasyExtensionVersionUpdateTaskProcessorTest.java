package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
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

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@IntegrationTest
@Transactional
@DisplayName("EasyExtensionVersionUpdateTaskProcessor Integration Tests")
class EasyExtensionVersionUpdateTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionVersionUpdateTaskProcessorTest.class);

    private static final String IMPEX_SETUP   = "/easycore/test/extension/task/processors/install/versionupdate/easyextensionversionupdatetaskprocessortest.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/extension/task/processors/install/versionupdate/easyextensionversionupdatetaskprocessortest-cleanup.impex";

    @Resource
    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private ModelService modelService;

    @Resource
    private ImportService importService;

    // =========================================================================
    // Lifecycle
    // =========================================================================

    @BeforeEach
    void setUp() throws Exception {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // =========================================================================
    // processTask — initial install (T00001-0)
    // =========================================================================

    @Test
    @DisplayName("processTask: initial install sets extension to installed with priority > 0")
    void processTask_initialInstall() {
        final EasyExtensionTaskModel lastTask = processAndGetLastTask("T00001-0");

        assertVersionUpdateTaskSucceeded(lastTask);
        final EasyExtensionModel extension = lastTask.getLocalEvent().getGlobalEvent().getExtension();
        assertTrue(extension.getInstalled(), "Extension must be installed after initial install");
        assertNotNull(extension.getPriority(), "Priority must be set after initial install");
        LOG.info("Priority after installation is {}", extension.getPriority());
        assertTrue(extension.getPriority() > 0, "Priority must be greater than 0");
    }

    // =========================================================================
    // processTask — subsequent events: priority must be preserved (parameterized)
    // =========================================================================

    static Stream<Arguments> subsequentEventScenarios() {
        return Stream.of(
                Arguments.of("install new version (T00002-0)", "T00002-0"),
                Arguments.of("reinstall (T00003-0)",           "T00003-0")
        );
    }

    @ParameterizedTest(name = "processTask: priority preserved after {0}")
    @MethodSource("subsequentEventScenarios")
    @DisplayName("processTask: subsequent events preserve the extension priority from the initial install")
    void processTask_subsequentEvent_preservesPriority(
            final String description,
            final String eventCode) {

        // Prerequisite: initial install must succeed first
        final EasyExtensionTaskModel initialTask = processAndGetLastTask("T00001-0");
        assertVersionUpdateTaskSucceeded(initialTask);
        final int priorityAfterInitialInstall =
                initialTask.getLocalEvent().getGlobalEvent().getExtension().getPriority();
        LOG.info("Priority before {} is {}", description, priorityAfterInitialInstall);

        // Act: process the subsequent event
        final EasyExtensionTaskModel lastTask = processAndGetLastTask(eventCode);

        // Assert
        assertVersionUpdateTaskSucceeded(lastTask);
        final EasyExtensionModel extension = lastTask.getLocalEvent().getGlobalEvent().getExtension();
        assertTrue(extension.getInstalled(), "Extension must still be installed after: " + description);
        assertNotNull(extension.getPriority(), "Priority must not be null after: " + description);
        LOG.info("Priority after {} is {}", description, extension.getPriority());
        assertEquals(priorityAfterInitialInstall, extension.getPriority(),
                "Priority must be unchanged after: " + description);
    }

    // =========================================================================
    // processTask — phase swap (flip/flop) on new-version install
    // =========================================================================

    @Test
    @DisplayName("processTask: installing a new version flips the extension phase (flip/flop)")
    void processTask_newVersionInstall_flipsPhase() {
        // Prerequisite: initial install must succeed and establish a currentPhase.
        final EasyExtensionTaskModel initialTask = processAndGetLastTask("T00001-0");
        assertVersionUpdateTaskSucceeded(initialTask);
        final EasyExtensionModel extensionAfterInstall =
                initialTask.getLocalEvent().getGlobalEvent().getExtension();
        final String phaseAfterInitialInstall = extensionAfterInstall.getCurrentPhase();
        assertNotNull(phaseAfterInitialInstall, "currentPhase must be set after initial install");

        // Act: install a new version of the already installed extension.
        final EasyExtensionTaskModel updateTask = processAndGetLastTask("T00002-0");
        assertVersionUpdateTaskSucceeded(updateTask);

        // Assert: the phase must have flipped, so that currentPhase points at the folder
        // where the new version's code was actually copied (flip vs flop).
        final EasyExtensionModel extensionAfterUpdate =
                updateTask.getLocalEvent().getGlobalEvent().getExtension();
        modelService.refresh(extensionAfterUpdate);
        assertNotEquals(phaseAfterInitialInstall, extensionAfterUpdate.getCurrentPhase(),
                "currentPhase must flip after installing a new version");
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /**
     * Processes all tasks for the given local event code and returns the last task
     * (expected to be the VERSIONUPDATE task).
     */
    private EasyExtensionTaskModel processAndGetLastTask(final String localEventCode) {
        final EasyLocalEventModel event = easyLocalEventService.getEventForCode(localEventCode);
        LOG.info("Priority before processing '{}' is {}",
                localEventCode, event.getGlobalEvent().getExtension().getPriority());

        event.getTasks().forEach(task ->
                easyExtensionTaskProcessors.get(task.getType()).forEach(p -> p.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));

        final EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask, "There must be at least one task for event: " + localEventCode);
        return lastTask;
    }

    /**
     * Asserts that the given task is a VERSIONUPDATE task that completed successfully.
     */
    private static void assertVersionUpdateTaskSucceeded(final EasyExtensionTaskModel task) {
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, task.getType(),
                "Last task must be VERSIONUPDATE");
        assertNotNull(task.getEndTime(),
                "End time must be set on a completed VERSIONUPDATE task");
        assertEquals(EasyEventStatusType.SUCCESS, task.getStatus(),
                "VERSIONUPDATE task must have SUCCESS status");
    }
}
