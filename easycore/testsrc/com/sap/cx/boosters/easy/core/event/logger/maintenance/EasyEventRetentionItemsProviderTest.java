package com.sap.cx.boosters.easy.core.event.logger.maintenance;

import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.cronjob.model.CronJobModel;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.cronjob.CronJobService;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@IntegrationTest
@Transactional
@DisplayName("EasyEventRetentionItemsProvider Integration Tests")
class EasyEventRetentionItemsProviderTest extends ServicelayerJUnit5BaseTest {

    private static final String RETENTION_CRON_JOB_CODE = "easy-event-log-retention-cleanup-cron-job";

    private static final String RETENTION_RULE_IMPEX      = "/easycore/test/event/maintenance/easyeventlogretention.impex";
    private static final String REPO_EXTENSION_IMPEX      = "/easycore/test/event/maintenance/repository-and-extension.impex";
    private static final String TEST_EVENTS_IMPEX         = "/easycore/test/event/maintenance/testRetentionExecutionForUpdateRepositoryEvents.impex";
    private static final String TEST_EVENTS_CLEANUP_IMPEX = "/easycore/test/event/maintenance/testRetentionExecutionForUpdateRepositoryEvents-cleanup.impex";
    private static final String REPO_EXTENSION_CLEANUP    = "/easycore/test/event/maintenance/repository-and-extension-cleanup.impex";
    private static final String RETENTION_RULE_CLEANUP    = "/easycore/test/event/maintenance/easyeventlogretention-cleanup.impex";

    @Resource
    private CronJobService cronJobService;

    @Resource
    private GenericDao<EasyEventModel> easyEventGenericDao;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(RETENTION_RULE_IMPEX, "utf-8"));
        importService.importData(new ClasspathImpExResource(REPO_EXTENSION_IMPEX, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(TEST_EVENTS_CLEANUP_IMPEX, "utf-8"));
        importService.importData(new ClasspathImpExResource(REPO_EXTENSION_CLEANUP, "utf-8"));
        importService.importData(new ClasspathImpExResource(RETENTION_RULE_CLEANUP, "utf-8"));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private CronJobModel getCronJob() {
        return cronJobService.getCronJob(RETENTION_CRON_JOB_CODE);
    }

    private List<EasyEventModel> loadTestEvents() {
        importService.importData(new ClasspathImpExResource(TEST_EVENTS_IMPEX, "utf-8"));
        return easyEventGenericDao.find();
    }

    // -------------------------------------------------------------------------
    // Tests
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Retention cron job exists and can be retrieved")
    void testRetentionCronJobExists() {
        final CronJobModel cronJob = getCronJob();
        assertNotNull(cronJob, "Retention cron job must exist after setup");
        assertEquals(RETENTION_CRON_JOB_CODE, cronJob.getCode(), "Cron job code must match");
    }

    @Test
    @DisplayName("Initial event count is 4 after importing test events")
    void testInitialEventCountAfterImport() {
        final List<EasyEventModel> events = loadTestEvents();
        assertNotNull(events, "Event list must not be null");
        assertFalse(events.isEmpty(), "Event list must not be empty after import");
        assertEquals(4, events.size(), "Expected 4 events after import (2 repository-level + 2 extension-level)");
    }

    @Test
    @DisplayName("Retention execution removes excess events, keeping 1 per entity (rule: itemsToRetain=1)")
    void testRetentionExecution() {
        // Verify pre-condition: 4 events exist
        final List<EasyEventModel> eventsBeforeRetention = loadTestEvents();
        assertNotNull(eventsBeforeRetention, "Event list must not be null before retention");
        assertEquals(4, eventsBeforeRetention.size(), "Expected 4 events before retention run");

        // Run retention cron job
        cronJobService.performCronJob(getCronJob(), true);

        // Verify post-condition: 2 events remain (1 per entity, as itemsToRetain=1)
        final List<EasyEventModel> eventsAfterRetention = easyEventGenericDao.find();
        assertNotNull(eventsAfterRetention, "Event list must not be null after retention");
        assertFalse(eventsAfterRetention.isEmpty(), "At least one event must remain after retention");
        assertEquals(2, eventsAfterRetention.size(),
                "Expected 2 events after retention: 1 repository-level event + 1 extension-level event retained");
    }

    @Test
    @DisplayName("Retention execution is idempotent: running cron job twice yields same result")
    void testRetentionExecutionIsIdempotent() {
        loadTestEvents();

        // First run
        cronJobService.performCronJob(getCronJob(), true);
        final int countAfterFirstRun = easyEventGenericDao.find().size();

        // Second run
        cronJobService.performCronJob(getCronJob(), true);
        final int countAfterSecondRun = easyEventGenericDao.find().size();

        assertEquals(countAfterFirstRun, countAfterSecondRun,
                "Running the retention cron job twice must yield the same event count (idempotent)");
    }

    @Test
    @DisplayName("No events are removed when the total count does not exceed itemsToRetain per entity")
    void testNoEventsRemovedWhenBelowRetentionThreshold() {
        // Deliberately do NOT import extra events; the repository and extension exist but have no events
        cronJobService.performCronJob(getCronJob(), true);

        final List<EasyEventModel> events = easyEventGenericDao.find();
        assertNotNull(events, "Event list must not be null");
        assertTrue(events.isEmpty(), "No events should be removed when none exist");
    }
}