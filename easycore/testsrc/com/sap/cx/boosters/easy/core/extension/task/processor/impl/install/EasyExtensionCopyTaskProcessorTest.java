package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.helper.impl.DefaultEasyCoreHelper;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.FileSystemUtils;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@IntegrationTest
@Transactional
@DisplayName("EasyExtensionCopyTaskProcessor Integration Tests")
class EasyExtensionCopyTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCopyTaskProcessorTest.class);

    private static final String IMPEX_SETUP   = "/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest-cleanup.impex";
    private static final String IMPEX_EVENT   = "/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest-event.impex";
    private static final String LOCAL_EVENT_CODE = "T00001-0";

    @Resource
    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private ModelService modelService;

    @Resource
    private EasyCoreHelper easyCoreHelper;

    @Resource
    private DefaultEasyCoreHelper easyConfigurationHelper;

    @Resource
    private ImportService importService;

    // =========================================================================
    // Lifecycle
    // =========================================================================

    @BeforeEach
    void setUp() throws Exception {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
        easyConfigurationHelper.setEasyRepositoryCheckHashEnabled(false);
        easyInstaller.updateRepository("easy-test-repository", false);
        easyConfigurationHelper.setEasyRepositoryCheckHashEnabled(true);
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // =========================================================================
    // processTask — parameterized over repository-directory presence
    // =========================================================================

    static Stream<Arguments> processTaskScenarios() {
        return Stream.of(
                Arguments.of("repository directory present → SUCCESS",          false, EasyEventStatusType.SUCCESS),
                Arguments.of("repository directory deleted → FAILED",           true,  EasyEventStatusType.FAILED)
        );
    }

    @ParameterizedTest(name = "processTask: {0}")
    @MethodSource("processTaskScenarios")
    @DisplayName("processTask() completes with expected status depending on repository directory availability")
    void processTask(
            final String description,
            final boolean deleteRepositoryDir,
            final EasyEventStatusType expectedStatus) {

        importService.importData(new ClasspathImpExResource(IMPEX_EVENT, "utf-8"));

        final EasyLocalEventModel event = easyLocalEventService.getEventForCode(LOCAL_EVENT_CODE);

        if (deleteRepositoryDir) {
            final File repositoryDirectory =
                    Path.of(easyCoreHelper.getRepositoryDirectory(event.getGlobalEvent().getExtension())).toFile();
            if (repositoryDirectory.exists()) {
                FileSystemUtils.deleteRecursively(repositoryDirectory);
            }
        }

        final Collection<EasyExtensionTaskModel> tasks = event.getTasks();
        final EasyExtensionTaskModel task = tasks.iterator().next();

        easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task));
        modelService.refresh(task);
        LOG.info(task.getLogs());

        assertNotNull(task.getEndTime(),
                "End time must be set after task processing for: " + description);
        assertEquals(expectedStatus, task.getStatus(),
                "Task status must be " + expectedStatus + " for: " + description);
    }
}
