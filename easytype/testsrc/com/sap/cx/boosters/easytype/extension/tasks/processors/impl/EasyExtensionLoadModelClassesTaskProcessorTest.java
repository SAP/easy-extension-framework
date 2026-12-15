package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@IntegrationTest
@Transactional
public class EasyExtensionLoadModelClassesTaskProcessorTest extends ServicelayerJUnit5BaseTest {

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
    private EasyClassesRegistry easyClassesRegistry;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() throws Exception {
        importService.importData(new ClasspathImpExResource("/easytype/test/extension/task/processors/install/loadmodels/easyextensionloadmodelstaskprocessortest-cleanup.impex", "utf-8"));
        importService.importData(new ClasspathImpExResource("/easytype/test/extension/task/processors/install/loadmodels/easyextensionloadmodelstaskprocessortest.impex", "utf-8"));
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource("/easytype/test/extension/task/processors/install/loadmodels/easyextensionloadmodelstaskprocessortest-cleanup.impex", "utf-8"));
    }

    @Test
    void processTask() throws Exception {
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.LOADMODELCLASSES, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());
        Class<?> loadedClass = easyTypesRegistry.loadClass("com.sap.cx.boosters.easy.demo.easytype.model.DemoModel", easyClassesRegistry.getGroovyClassLoader());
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

    /**
     * Parameterized test verifying that each known getter/setter pair declared on
     * the loaded model class is reachable by name.
     */
    @ParameterizedTest(name = "DemoModel should expose method: {0}")
    @ValueSource(strings = {"getCode", "getMessage", "setCode", "setMessage"})
    void processTask_loadedClass_shouldExposeExpectedMethods(String methodName) {
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);

        Class<?> loadedClass = easyTypesRegistry.loadClass("com.sap.cx.boosters.easy.demo.easytype.model.DemoModel", easyClassesRegistry.getGroovyClassLoader());
        assertNotNull(loadedClass);

        boolean found = java.util.Arrays.stream(loadedClass.getDeclaredMethods())
                .anyMatch(m -> m.getName().equals(methodName));
        org.junit.jupiter.api.Assertions.assertTrue(found,
                "Expected method '" + methodName + "' to be present on loaded class");
    }
}
