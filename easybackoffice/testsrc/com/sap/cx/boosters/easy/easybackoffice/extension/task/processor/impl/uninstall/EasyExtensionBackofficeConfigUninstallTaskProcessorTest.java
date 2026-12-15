package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.uninstall;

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
@DisplayName("EasyExtensionBackofficeConfigUninstallTaskProcessor Integration Tests")
class EasyExtensionBackofficeConfigUninstallTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionBackofficeConfigUninstallTaskProcessorTest.class);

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
        importService.importData(new ClasspathImpExResource("/easybackoffice/test/extension/task/processors/uninstall/easyextensionbackofficeconfiguninstalltaskprocessortest-cleanup.impex", "utf-8"));
        importService.importData(new ClasspathImpExResource("/easybackoffice/test/extension/task/processors/uninstall/easyextensionbackofficeconfiguninstalltaskprocessortest.impex", "utf-8"));
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource("/easybackoffice/test/extension/task/processors/uninstall/easyextensionbackofficeconfiguninstalltaskprocessortest-cleanup.impex", "utf-8"));
    }

    @Test
    @DisplayName("processTask() for install event should complete with BACKOFFICECONFIGUPDATE task in SUCCESS status")
    void processTask_installEvent_shouldSucceed() {
        // given
        final EasyLocalEventModel installEvent = easyLocalEventService.getEventForCode("T00001-0");

        // when
        installEvent.getTasks().forEach(task ->
                easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        modelService.refresh(installEvent);
        installEvent.getTasks().forEach(task -> LOG.info(task.getLogs()));

        // then
        final EasyExtensionTaskModel installTask = installEvent.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(installTask, "Last install task must not be null");
        assertEquals(EasyExtensionTaskType.BACKOFFICECONFIGUPDATE, installTask.getType(),
                "Install task type should be BACKOFFICECONFIGUPDATE");
        assertNotNull(installTask.getEndTime(), "End time must be set after install task processing");
        assertEquals(EasyEventStatusType.SUCCESS, installTask.getStatus(),
                "Install task status must be SUCCESS");
    }

    @Test
    @DisplayName("processTask() for uninstall event should complete with BACKOFFICECONFIGUNINSTALL task in SUCCESS status")
    void processTask_uninstallEvent_shouldSucceed() {
        // given
        final EasyLocalEventModel uninstallEvent = easyLocalEventService.getEventForCode("T00002-0");

        // when
        uninstallEvent.getTasks().forEach(task ->
                easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        modelService.refresh(uninstallEvent);
        uninstallEvent.getTasks().forEach(task -> LOG.info(task.getLogs()));

        // then
        final EasyExtensionTaskModel uninstallTask = uninstallEvent.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(uninstallTask, "Last uninstall task must not be null");
        assertEquals(EasyExtensionTaskType.BACKOFFICECONFIGUNINSTALL, uninstallTask.getType(),
                "Uninstall task type should be BACKOFFICECONFIGUNINSTALL");
        assertNotNull(uninstallTask.getEndTime(), "End time must be set after uninstall task processing");
        assertEquals(EasyEventStatusType.SUCCESS, uninstallTask.getStatus(),
                "Uninstall task status must be SUCCESS");
    }
}