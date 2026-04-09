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
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyExtensionVersionUpdateTaskProcessorTest extends ServicelayerTransactionalTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionVersionUpdateTaskProcessorTest.class);

    @Resource
    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private ModelService modelService;

    @Before
    public void setUp() throws Exception {
        importCsv("/easycore/test/extension/task/processors/install/versionupdate/easyextensionversionupdatetaskprocessortest-cleanup.impex", "utf-8");
        importCsv("/easycore/test/extension/task/processors/install/versionupdate/easyextensionversionupdatetaskprocessortest.impex", "utf-8");
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/extension/task/processors/install/versionupdate/easyextensionversionupdatetaskprocessortest-cleanup.impex", "utf-8");
    }

    @Test
    public void processTask() {
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        logPriorityBeforeInstallation(event);
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());

        EasyExtensionModel extension = lastTask.getLocalEvent().getGlobalEvent().getExtension();
        assertTrue(extension.getInstalled());
        assertNotNull(extension.getPriority());
        logPriorityAfterInstallation(extension);
        assertTrue(extension.getPriority() > 0);
    }

    private static void logPriorityAfterInstallation(EasyExtensionModel extension) {
        LOG.info("Priority after installation is {}", extension.getPriority());
    }

    @Test
    public void processTask_InstallNewVersion() {
        this.processTask();
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00002-0");
        int previousPriority = event.getGlobalEvent().getExtension().getPriority();
        logPriorityBeforeInstallation(event);
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());

        EasyExtensionModel extension = lastTask.getLocalEvent().getGlobalEvent().getExtension();
        assertTrue(extension.getInstalled());
        assertNotNull(extension.getPriority());
        logPriorityAfterInstallation(extension);
        int updatedPriority = extension.getPriority();
        assertEquals(previousPriority, updatedPriority);
    }

    private static void logPriorityBeforeInstallation(EasyLocalEventModel event) {
        LOG.info("Priority before installation is {}", event.getGlobalEvent().getExtension().getPriority());
    }

    @Test
    public void processTask_ReInstall() {
        this.processTask();
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00003-0");
        int previousPriority = event.getGlobalEvent().getExtension().getPriority();
        logPriorityBeforeInstallation(event);
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.VERSIONUPDATE, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());

        EasyExtensionModel extension = lastTask.getLocalEvent().getGlobalEvent().getExtension();
        assertTrue(extension.getInstalled());
        assertNotNull(extension.getPriority());
        logPriorityAfterInstallation(extension);
        int updatedPriority = extension.getPriority();
        assertEquals(previousPriority, updatedPriority);
    }
}
