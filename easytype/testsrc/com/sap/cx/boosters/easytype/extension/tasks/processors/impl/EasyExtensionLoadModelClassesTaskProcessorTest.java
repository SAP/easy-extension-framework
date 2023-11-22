package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.install.EasyExtensionLoadBeansTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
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
public class EasyExtensionLoadModelClassesTaskProcessorTest extends ServicelayerTransactionalTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadModelClassesTaskProcessorTest.class);

    @Resource
    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private ModelService modelService;

    @Resource
    private EasyTypesRegistry easyTypesRegistry;

    @Resource
    private EasyExtensionLoadBeansTaskProcessor easyExtensionLoadBeansTaskProcessor;

    @Before
    public void setUp() throws Exception {
        importCsv("/easytype/test/extension/task/processors/install/loadmodels/easyextensionloadmodelstaskprocessortest-cleanup.impex", "utf-8");
        importCsv("/easytype/test/extension/task/processors/install/loadmodels/easyextensionloadmodelstaskprocessortest.impex", "utf-8");
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easytype/test/extension/task/processors/install/loadmodels/easyextensionloadmodelstaskprocessortest-cleanup.impex", "utf-8");
    }

    @Test
    public void processTask() throws Exception {
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.LOADMODELCLASSES, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());
        Class<?> loadedClass = easyTypesRegistry.loadClass("com.sap.cx.boosters.easy.demo.easytype.model.DemoModel", easyExtensionLoadBeansTaskProcessor.getModelsGroovyClassLoader());
        assertNotNull(loadedClass);
        Object demoModelInstance = loadedClass.getDeclaredConstructor().newInstance();
        Method setCodeMethod = loadedClass.getDeclaredMethod("setCode", String.class);
        Method setMessageMethod = loadedClass.getDeclaredMethod("setMessage", String.class);
        setCodeMethod.invoke(demoModelInstance, "DemoCode");
        setMessageMethod.invoke(demoModelInstance, "Demo Code");

        Method getCodeMethod = loadedClass.getDeclaredMethod("getCode");
        Method getMessageMethod = loadedClass.getDeclaredMethod("getMessage");

        assertEquals("DemoCode", getCodeMethod.invoke(demoModelInstance));
        assertEquals("Demo Code", getMessageMethod.invoke(demoModelInstance));
    }
}
