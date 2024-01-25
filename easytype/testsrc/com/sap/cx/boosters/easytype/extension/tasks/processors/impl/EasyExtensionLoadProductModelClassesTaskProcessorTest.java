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
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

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
    public void processTask() throws Exception {

        processEvent("T00011-0");
        processEvent("T00012-0");

        var clazz = easyTypesRegistry.getModelClass("Product");
        var fields = Arrays.stream(clazz.getFields()).toList();
        var methods = Arrays.stream(clazz.getMethods()).toList();

        LOG.info("model class: {}",clazz.getName());
        // fields.forEach(it -> LOG.info(it.getName()));
        // methods.forEach(it -> LOG.info(it.getName()));

        assertTrue(fields.stream().filter(it -> it.getName().equals("MARKETINGCATEGORY")).findAny().isPresent());
        assertTrue(fields.stream().filter(it -> it.getName().equals("TECHNICALCATEGORY")).findAny().isPresent());
        assertTrue(methods.stream().filter(it -> it.getName().equals("getMarketingCategory")).findAny().isPresent());
        assertTrue(methods.stream().filter(it -> it.getName().equals("setMarketingCategory")).findAny().isPresent());
        assertTrue(methods.stream().filter(it -> it.getName().equals("getTechnicalCategory")).findAny().isPresent());
        assertTrue(methods.stream().filter(it -> it.getName().equals("setTechnicalCategory")).findAny().isPresent());

    }
}
