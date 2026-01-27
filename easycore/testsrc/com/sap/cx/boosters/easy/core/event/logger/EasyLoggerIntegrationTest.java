package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyLoggerIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyLogger easyLogger;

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
        EasyLocalEventModel event = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId)).getFirst();
        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.RUNNING, localEvents.getFirst().getStatus());
    }

    @Test
    public void logMessage() {
        String eventId = "000020JB-0";
        EasyLocalEventModel event = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId)).getFirst();
        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        easyLogger.logMessage(event, EasyExtensionTaskType.UPDATEREPOSITORY, "Test log message");

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.RUNNING, localEvents.getFirst().getStatus());
    }

    @Test
    public void logWarning() {
        String eventId = "000020JB-0";
        EasyLocalEventModel event = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId)).getFirst();
        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        easyLogger.logWarning(event, EasyExtensionTaskType.UPDATEREPOSITORY, "Test warning");

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.WARNING, localEvents.getFirst().getStatus());
    }

    @Test
    public void logError() {
        String eventId = "000020JB-0";
        EasyLocalEventModel event = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId)).getFirst();
        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        easyLogger.logError(event, EasyExtensionTaskType.UPDATEREPOSITORY, new Exception("Test exception"));

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.FAILED, localEvents.getFirst().getStatus());
    }

    @Test
    public void logEnd() {
        String eventId = "000020JB-0";
        EasyLocalEventModel event = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId)).getFirst();
        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        easyLogger.logEnd(event, EasyExtensionTaskType.UPDATEREPOSITORY);

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(EasyEventStatusType.SUCCESS, localEvents.getFirst().getStatus());
    }

    @Test
    public void getLogsForEvent() {
        String globalEventId = "000020JB";
        String eventId = "000020JB-0";
        EasyLocalEventModel event = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId)).getFirst();
        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        easyLogger.logEnd(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        EasyEventLogData logs = easyLogger.getLogsForEvent(globalEventId);
        assertNotNull(logs);
        assertEquals(EasyEventStatusType.SUCCESS.getCode(), logs.getStatus());
    }

}