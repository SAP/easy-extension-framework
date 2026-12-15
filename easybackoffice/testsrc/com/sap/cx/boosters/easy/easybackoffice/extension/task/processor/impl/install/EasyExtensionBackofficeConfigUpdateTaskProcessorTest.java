package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@IntegrationTest
@Transactional
@DisplayName("EasyExtensionBackofficeConfigUpdateTaskProcessor Integration Tests")
class EasyExtensionBackofficeConfigUpdateTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionBackofficeConfigUpdateTaskProcessorTest.class);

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

    @BeforeEach
    void setUp() throws Exception {
        importService.importData(new ClasspathImpExResource("/easybackoffice/test/extension/task/processors/install/backofficeconfigupdate/easyextensionbackofficeconfigupdatetaskprocessortest-cleanup.impex", "utf-8"));
        importService.importData(new ClasspathImpExResource("/easybackoffice/test/extension/task/processors/install/backofficeconfigupdate/easyextensionbackofficeconfigupdatetaskprocessortest.impex", "utf-8"));
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource("/easybackoffice/test/extension/task/processors/install/backofficeconfigupdate/easyextensionbackofficeconfigupdatetaskprocessortest-cleanup.impex", "utf-8"));
    }

    @Test
    @DisplayName("processTask() should complete successfully and set task status to SUCCESS")
    void processTask() {
        // given
        final EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");

        // when
        event.getTasks().forEach(task ->
                easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        modelService.refresh(event);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));

        // then
        final EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask, "Last task must not be null");
        assertEquals(EasyExtensionTaskType.BACKOFFICECONFIGUPDATE, lastTask.getType(),
                "Task type should be BACKOFFICECONFIGUPDATE");
        assertNotNull(lastTask.getEndTime(), "End time must be set after task processing");
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus(),
                "Task status must be SUCCESS");
    }
}