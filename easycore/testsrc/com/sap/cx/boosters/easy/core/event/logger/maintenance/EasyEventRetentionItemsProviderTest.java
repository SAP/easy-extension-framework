package com.sap.cx.boosters.easy.core.event.logger.maintenance;

import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.cronjob.model.CronJobModel;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.cronjob.CronJobService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.List;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyEventRetentionItemsProviderTest extends ServicelayerTransactionalTest {

    @Resource
    private CronJobService cronJobService;

    @Resource
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Before
    public void setUp() throws Exception {
        importCsv("/easycore/test/event/maintenance/easyeventlogretention.impex", "utf-8");
        importCsv("/easycore/test/event/maintenance/repository-and-extension.impex", "utf-8");
    }

    private CronJobModel getCronJob() {
        return cronJobService.getCronJob("easy-event-log-retention-cleanup-cron-job");
    }

    @Test
    public void testRetentionExecution() throws Exception {
        importCsv("/easycore/test/event/maintenance/testRetentionExecutionForUpdateRepositoryEvents.impex", "utf-8");
        List<EasyEventModel> events = easyEventGenericDao.find();
        assertNotNull(events);
        assertFalse(events.isEmpty());
        assertEquals(4, events.size());
        cronJobService.performCronJob(getCronJob(), true);
        events = easyEventGenericDao.find();
        assertNotNull(events);
        assertFalse(events.isEmpty());
        assertEquals(2, events.size());
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/event/maintenance/testRetentionExecutionForUpdateRepositoryEvents-cleanup.impex", "utf-8");
        importCsv("/easycore/test/event/maintenance/repository-and-extension-cleanup.impex", "utf-8");
        importCsv("/easycore/test/event/maintenance/easyeventlogretention-cleanup.impex", "utf-8");
    }

}