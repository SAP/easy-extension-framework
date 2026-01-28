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
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.FileSystemUtils;

import jakarta.annotation.Resource;
import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@IntegrationTest
public class EasyExtensionCopyTaskProcessorTest extends ServicelayerTransactionalTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCopyTaskProcessorTest.class);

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

    @Before
    public void setUp() throws Exception {
        importCsv("/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest-cleanup.impex", "utf-8");
        importCsv("/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest.impex", "utf-8");
        easyConfigurationHelper.setEasyRepositoryCheckHashEnabled(false);
        easyInstaller.updateRepository("easy-test-repository", false);
        easyConfigurationHelper.setEasyRepositoryCheckHashEnabled(true);
    }

    @Test
    public void processTask() throws Exception{
        importCsv("/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest-event.impex", "utf-8");
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        Collection<EasyExtensionTaskModel> tasks = event.getTasks();
        EasyExtensionTaskModel task = tasks.iterator().next();
        easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task));
        modelService.refresh(task);
        LOG.info(task.getLogs());
        assertNotNull(task.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, task.getStatus());
    }

    @Test
    public void processTaskExtensionNotAvailableInRepositoryDirectory() throws Exception{
        importCsv("/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest-event.impex", "utf-8");
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        File repositoryDirectory = Path.of(easyCoreHelper.getRepositoryDirectory(event.getGlobalEvent().getExtension())).toFile();
        if (repositoryDirectory.exists()) {
            FileSystemUtils.deleteRecursively(repositoryDirectory);
        }
        Collection<EasyExtensionTaskModel> tasks = event.getTasks();
        EasyExtensionTaskModel task = tasks.iterator().next();
        easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task));
        modelService.refresh(task);
        LOG.info(task.getLogs());
        assertNotNull(task.getEndTime());
        assertEquals(EasyEventStatusType.FAILED, task.getStatus());
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/extension/task/processors/install/copy/easyextensioncopytaskprocessortest-cleanup.impex", "utf-8");
    }
}
