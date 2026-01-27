package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyLogEventListenerTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyLogEventListener easyLogEventListener;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Before
    public void setUp() throws Exception {
        importCsv("/easycore/test/event/logger/easycore-easyeventlogger-integration-test.impex", "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv("/easycore/test/event/logger/easycore-easyeventlogger-integration-test-cleanup.impex", "utf-8");
    }

    @Test
    public void onEventSetMessageToLocalEvent() {
        String code = "000020JB-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.VALIDATION);
        logEvent.setMessage("Test Message");
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertTrue(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getLogs());
    }

    @Test
    public void onEventSetWarningToLocalEvent() {
        String code = "000020JB-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.VALIDATION);
        logEvent.setWarning("Warning Message");
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertTrue(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getLogs());
    }

    @Test
    public void onEventSetWarningWithExceptionToLocalEvent() {
        String code = "000020JB-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.VALIDATION);
        logEvent.setWarning("Warning Message");
        logEvent.setException(new EasyCoreException("Test Exception Message"));
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertTrue(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getLogs());
    }

    @Test
    public void onEventSetExceptionToLocalEvent() {
        String code = "000020JB-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.VALIDATION);
        logEvent.setException(new EasyCoreException("Test Exception Message"));
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertTrue(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getLogs());
    }

    @Test
    public void onEventWithMessageToTask() {
        String code = "000020JC-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.EXTENSIONCOPY);
        logEvent.setMessage("Test Message");
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertFalse(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getTasks().iterator().next());
        assertNotNull(localEvent.getTasks().iterator().next().getLogs());
    }

    @Test
    public void onEventSetWarningToTask() {
        String code = "000020JC-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.EXTENSIONCOPY);
        logEvent.setWarning("Warning Message");
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertFalse(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getTasks().iterator().next());
        assertNotNull(localEvent.getTasks().iterator().next().getLogs());
    }

    @Test
    public void onEventSetWarningWithExceptionToTask() {
        String code = "000020JC-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.EXTENSIONCOPY);
        logEvent.setWarning("Warning Message");
        logEvent.setException(new EasyCoreException("Test Exception Message"));
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertFalse(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getTasks().iterator().next());
        assertNotNull(localEvent.getTasks().iterator().next().getLogs());
    }

    @Test
    public void onEventSetExceptionToTask() {
        String code = "000020JC-0";
        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.EXTENSIONCOPY);
        logEvent.setException(new EasyCoreException("Test Exception Message"));
        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);

        assertNotNull(localEvent.getTasks());
        assertFalse(localEvent.getTasks().isEmpty());
        assertNotNull(localEvent.getTasks().iterator().next());
        assertNotNull(localEvent.getTasks().iterator().next().getLogs());
    }
}