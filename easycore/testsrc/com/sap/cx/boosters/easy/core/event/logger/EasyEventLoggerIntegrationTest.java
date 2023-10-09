package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyEventLoggerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyEventLogger easyEventLogger;

    @Resource
    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    @Before
    public void setUp() throws Exception {
        importCsv("/easycore/test/event/logger/easycore-easyeventlogger-integration-test.impex", "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/event/logger/easycore-easyeventlogger-integration-test-cleanup.impex", "utf-8");
    }

    @Test
    public void logStart() {
        String eventId = "000020JB-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.RUNNING, localEvents.get(0).getStatus());
    }

    @Test
    public void logMessage() {
        String eventId = "000020JB-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
        easyEventLogger.logMessage(eventId, EasyEventTask.UPDATEREPOSITORY, "Test log message");

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.RUNNING, localEvents.get(0).getStatus());
    }

    @Test
    public void logWarning() {
        String eventId = "000020JB-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
        easyEventLogger.logWarning(eventId, EasyEventTask.UPDATEREPOSITORY, "Test warning");

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.RUNNING, localEvents.get(0).getStatus());
    }

    @Test
    public void logError() {
        String eventId = "000020JB-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
        easyEventLogger.logError(eventId, EasyEventTask.UPDATEREPOSITORY, new Exception("Test exception"));

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.FAILED, localEvents.get(0).getStatus());
    }

    @Test
    public void logEnd() {
        String eventId = "000020JB-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
        easyEventLogger.logEnd(eventId, EasyEventTask.UPDATEREPOSITORY);

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.SUCCESS, localEvents.get(0).getStatus());
    }

    @Test
    public void getLogsForEvent() {
        String globalEventId = "000020JB";
        String eventId = "000020JB-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
        easyEventLogger.logEnd(eventId, EasyEventTask.UPDATEREPOSITORY);
        EasyEventLogData logs = easyEventLogger.getLogsForEvent(globalEventId);
        assertNotNull(logs);
        assertEquals(EasyEventStatusType.SUCCESS.getCode(), logs.getStatus());
    }

    @Test
    public void getLatestLogs() {
        String eventId = "000020JD-0";
        easyEventLogger.logStart(eventId, EasyEventTask.EXTENSIONCOPY);
        easyEventLogger.logEnd(eventId, EasyEventTask.EXTENSIONCOPY);
        EasyEventLogData logs = easyEventLogger.getLatestLogs("easy-test-repository", "demo");
        assertNotNull(logs);
        assertEquals(EasyEventStatusType.SUCCESS.getCode(), logs.getStatus());
    }

    @Test
    public void getLatestEvent() {
        String eventId = "000020JD-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
        easyEventLogger.logEnd(eventId, EasyEventTask.UPDATEREPOSITORY);
        EasyEventModel event = easyEventLogger.getLatestEvent("easy-test-repository", "demo");
        assertNotNull(event);
        assertEquals("000020JD", event.getCode());
    }

    @Test
    public void getEventCompletionProgress() {
        String eventId = "000020JD-0";
        easyEventLogger.logStart(eventId, EasyEventTask.UPDATEREPOSITORY);
        easyEventLogger.logEnd(eventId, EasyEventTask.UPDATEREPOSITORY);
        EasyEventModel event = easyEventLogger.getLatestEvent("easy-test-repository", "demo");
        assertNotNull(eventId);
        assertEquals(100, easyEventLogger.getEventCompletionProgress(event));
    }
}