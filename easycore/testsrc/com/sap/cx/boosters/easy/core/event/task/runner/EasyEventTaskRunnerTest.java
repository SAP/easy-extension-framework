package com.sap.cx.boosters.easy.core.event.task.runner;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskRunner;
import de.hybris.platform.task.TaskService;
import de.hybris.platform.util.Utilities;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.io.File;
import java.sql.Date;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;


@IntegrationTest
public class EasyEventTaskRunnerTest extends ServicelayerTransactionalTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEventTaskRunnerTest.class);

    @Resource
    private TaskRunner<TaskModel> easyEventTaskRunner;

    @Resource
    private ModelService modelService;

    @Resource
    private TaskService taskService;

    @Resource
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Before
    public void setUp() throws Exception {
        File testRepoDir = new File(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath() + "/easy-test-repository");
        if (!testRepoDir.exists()) {
            LOG.info("Creation status for repo directory: {}", testRepoDir.createNewFile());
        }
        importCsv("/easycore/test/event/task/runner/easycore-easyeventtaskrunner-integration-test.impex", "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/event/task/runner/easycore-easyeventtaskrunner-integration-test-cleanup.impex", "utf-8");
    }


    @Test
    public void run() throws EasyCoreException {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, "000020JD"));
        assertNotNull(events);
        assertFalse(events.isEmpty());
        assertEquals(1, events.size());
        EasyEventModel easyEvent = events.getFirst();
        assertNotNull(easyEvent);
        easyRepositoryService.updateRepository(easyEvent.getRepository(), null, true);
        TaskModel task = modelService.create(TaskModel.class);

        task.setContextItem(easyEvent);
        task.setExecutionDate(any(Date.class));

        easyEventTaskRunner.run(taskService, task);

        modelService.refresh(easyEvent);
        assertEquals(EasyEventStatusType.SUCCESS, easyEvent.getStatus());
        assertTrue(easyEvent.getExtension().getInstalled());
    }

    @Test
    public void runExceptionInTask() throws EasyCoreException {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, "000020JE"));
        assertNotNull(events);
        assertFalse(events.isEmpty());
        assertEquals(1, events.size());
        EasyEventModel easyEvent = events.getFirst();
        assertNotNull(easyEvent);
        easyRepositoryService.updateRepository(easyEvent.getRepository(), null, true);
        TaskModel task = modelService.create(TaskModel.class);

        task.setContextItem(easyEvent);
        task.setExecutionDate(any(Date.class));

        easyEventTaskRunner.run(taskService, task);

        modelService.refresh(easyEvent);
        assertEquals(EasyEventStatusType.FAILED, easyEvent.getStatus());
    }

    @Test
    public void handleError() {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, "000020JD"));
        assertNotNull(events);
        assertFalse(events.isEmpty());
        assertEquals(1, events.size());
        EasyEventModel easyEvent = events.getFirst();
        assertNotNull(easyEvent);

        TaskModel task = modelService.create(TaskModel.class);

        task.setContextItem(easyEvent);
        task.setExecutionDate(any(Date.class));

        easyEventTaskRunner.handleError(taskService, task, new IllegalStateException("Test Exception"));
        assertFalse(easyEvent.getExtension().getInstalled());
    }
}