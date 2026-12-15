package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@IntegrationTest
@Transactional
@DisplayName("EasyExtensionImpExImportTaskProcessor Integration Tests")
class EasyExtensionImpExImportTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTaskProcessorTest.class);

    private static final String IMPEX_SETUP   = "/easycore/test/extension/task/processors/install/impeximport/easyextensionimpeximporttaskprocessortest.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/extension/task/processors/install/impeximport/easyextensionimpeximporttaskprocessortest-cleanup.impex";
    private static final String LOCAL_EVENT_CODE   = "T00001-0";
    private static final String TEST_USER_UID      = "easyImpExImportTaskTestUser";
    private static final String TEST_USER_NAME     = "Easy ImpEx Import Task TestUser";

    @Resource
    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private ModelService modelService;

    @Resource
    private UserService userService;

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
    // processTask
    // =========================================================================

    @Test
    @DisplayName("processTask() succeeds and creates the expected user from the imported ImpEx data")
    void processTask() {
        final EasyLocalEventModel event = easyLocalEventService.getEventForCode(LOCAL_EVENT_CODE);

        event.getTasks().forEach(task ->
                easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));

        final EasyExtensionTaskModel lastTask =
                event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask, "There must be at least one task for event: " + LOCAL_EVENT_CODE);
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, lastTask.getType(),
                "Last task must be of type IMPEXIMPORT");
        assertNotNull(lastTask.getEndTime(),
                "End time must be set after task processing");
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus(),
                "Task status must be SUCCESS");

        final UserModel testUser = userService.getUserForUID(TEST_USER_UID);
        assertNotNull(testUser, "User '" + TEST_USER_UID + "' must exist after ImpEx import");
        assertEquals(TEST_USER_NAME, testUser.getName(),
                "User name must match the value imported by the ImpEx");
    }
}
