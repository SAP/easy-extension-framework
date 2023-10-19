package com.sap.cx.boosters.easy.core.extension.task.processor.impl.uninstall;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@IntegrationTest
public class EasyExtensionImpExImportTaskProcessorTest extends ServicelayerTransactionalTest {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTaskProcessorTest.class);

    @Resource
    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private ModelService modelService;

    @Resource
    private UserService userService;

    @Before
    public void setUp() throws Exception {
        importCsv("/easycore/test/extension/task/processors/uninstall/impeximport/easyextensionimpeximporttaskprocessortest-cleanup.impex", "utf-8");
        importCsv("/easycore/test/extension/task/processors/uninstall/impeximport/easyextensionimpeximporttaskprocessortest.impex", "utf-8");
        easyInstaller.updateRepository("easy-test-repository", false);
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/extension/task/processors/uninstall/impeximport/easyextensionimpeximporttaskprocessortest-cleanup.impex", "utf-8");
    }

    @Test(expected = UnknownIdentifierException.class)
    public void processTask() {
        UserModel testUser = userService.getUserForUID("easyImpExImportTaskTestUser");
        assertNotNull(testUser);
        EasyLocalEventModel event = easyLocalEventService.getEventForCode("T00001-0");
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        EasyExtensionTaskModel lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.EXTENSIONCOPY, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());

        event = easyLocalEventService.getEventForCode("T00002-0");
        event.getTasks().forEach(task -> easyExtensionTaskProcessors.get(task.getType()).forEach(processor -> processor.process(task)));
        event.getTasks().forEach(modelService::refresh);
        event.getTasks().forEach(task -> LOG.info(task.getLogs()));
        lastTask = event.getTasks().stream().reduce((f, s) -> s).orElse(null);
        assertNotNull(lastTask);
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, lastTask.getType());
        assertNotNull(lastTask.getEndTime());
        assertEquals(EasyEventStatusType.SUCCESS, lastTask.getStatus());

        userService.getUserForUID("easyImpExImportTaskTestUser");
    }
}