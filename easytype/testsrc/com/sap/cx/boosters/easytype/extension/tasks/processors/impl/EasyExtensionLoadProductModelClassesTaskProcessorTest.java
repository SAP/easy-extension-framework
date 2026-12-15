package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
public class EasyExtensionLoadProductModelClassesTaskProcessorTest extends ServicelayerJUnit5BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadProductModelClassesTaskProcessorTest.class);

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
    private ImportService importService;

    @BeforeEach
    void setUp() throws Exception {
        importService.importData(new ClasspathImpExResource("/easytype/test/extension/task/processors/install/productupdate/easyextensioneasytypetaskprocessortest-cleanup.impex", "utf-8"));
        importService.importData(new ClasspathImpExResource("/easytype/test/extension/task/processors/install/productupdate/easyextensioneasytypetaskprocessortest.impex", "utf-8"));
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource("/easytype/test/extension/task/processors/install/productupdate/easyextensioneasytypetaskprocessortest-cleanup.impex", "utf-8"));
    }

    private void processEvent(String eventCode) {
        EasyLocalEventModel event = easyLocalEventService.getEventForCode(eventCode);
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
    }

    @Test
    void processTask() {
        processEvent("T00011-0");
        processEvent("T00012-0");

        var clazz = easyTypesRegistry.getModelClass("Product");
        var fields = Arrays.stream(clazz.getFields()).toList();
        var methods = Arrays.stream(clazz.getMethods()).toList();

        LOG.info("model class: {}", clazz.getName());

        assertTrue(fields.stream().anyMatch(it -> it.getName().equals("MARKETINGCATEGORY")));
        assertTrue(fields.stream().anyMatch(it -> it.getName().equals("TECHNICALCATEGORY")));
        assertTrue(methods.stream().anyMatch(it -> it.getName().equals("getMarketingCategory")));
        assertTrue(methods.stream().anyMatch(it -> it.getName().equals("setMarketingCategory")));
        assertTrue(methods.stream().anyMatch(it -> it.getName().equals("getTechnicalCategory")));
        assertTrue(methods.stream().anyMatch(it -> it.getName().equals("setTechnicalCategory")));
    }

    @ParameterizedTest(name = "Product model should expose field: {0}")
    @ValueSource(strings = {"MARKETINGCATEGORY", "TECHNICALCATEGORY"})
    void processTask_productModelClass_shouldExposeExpectedFields(String fieldName) {
        processEvent("T00011-0");
        processEvent("T00012-0");

        var clazz = easyTypesRegistry.getModelClass("Product");
        var fields = Arrays.stream(clazz.getFields()).toList();
        assertTrue(fields.stream().anyMatch(it -> it.getName().equals(fieldName)),
                "Expected field '" + fieldName + "' on Product model class");
    }

    @ParameterizedTest(name = "Product model should expose method: {0}")
    @ValueSource(strings = {"getMarketingCategory", "setMarketingCategory", "getTechnicalCategory", "setTechnicalCategory"})
    void processTask_productModelClass_shouldExposeExpectedMethods(String methodName) {
        processEvent("T00011-0");
        processEvent("T00012-0");

        var clazz = easyTypesRegistry.getModelClass("Product");
        var methods = Arrays.stream(clazz.getMethods()).toList();
        assertTrue(methods.stream().anyMatch(it -> it.getName().equals(methodName)),
                "Expected method '" + methodName + "' on Product model class");
    }
}
