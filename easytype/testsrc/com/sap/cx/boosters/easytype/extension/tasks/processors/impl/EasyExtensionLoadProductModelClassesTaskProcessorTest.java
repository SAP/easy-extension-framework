package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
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

import jakarta.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertTrue;

@IntegrationTest
public class EasyExtensionLoadProductModelClassesTaskProcessorTest extends ServicelayerTransactionalTest {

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

    @Before
    public void setUp() throws Exception {
        importCsv("/easytype/test/extension/task/processors/install/productupdate/easyextensioneasytypetaskprocessortest-cleanup.impex", "utf-8");
        importCsv("/easytype/test/extension/task/processors/install/productupdate/easyextensioneasytypetaskprocessortest.impex", "utf-8");
        easyInstaller.updateRepository("easy-test-repository", false);
    }


    @After
    public void tearDown() throws Exception {
        importCsv("/easytype/test/extension/task/processors/install/productupdate/easyextensioneasytypetaskprocessortest-cleanup.impex", "utf-8");
    }

    private void processEvent(String eventCode) {

        EasyLocalEventModel event = easyLocalEventService.getEventForCode(eventCode);
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));

    }

    @Test
    public void processTask() {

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
}
