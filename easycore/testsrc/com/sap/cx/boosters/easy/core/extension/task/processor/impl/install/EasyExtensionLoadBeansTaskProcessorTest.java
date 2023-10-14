package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@IntegrationTest
public class EasyExtensionLoadBeansTaskProcessorTest extends ServicelayerTransactionalTest {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadBeansTaskProcessorTest.class);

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
        importCsv("/easycore/test/extension/task/processors/install/loadbeans/easyextensionloadbeanstaskprocessortest-cleanup.impex", "utf-8");
        importCsv("/easycore/test/extension/task/processors/install/loadbeans/easyextensionloadbeanstaskprocessortest.impex", "utf-8");
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/extension/task/processors/install/loadbeans/easyextensionloadbeanstaskprocessortest-cleanup.impex", "utf-8");
    }

    @Test
    public void processTask() throws Exception {
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.LOADBEANS, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());

        Object beanFromEasyExtension = Registry.getApplicationContext().getBean("easyExtensionDemoTestService");

        Method method = beanFromEasyExtension.getClass().getMethod("getMessage");

        String message = (String) method.invoke(beanFromEasyExtension);

        assertEquals("hello Demo", message);

    }
}