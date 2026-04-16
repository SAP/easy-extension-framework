package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.annotation.Resource;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@IntegrationTest
@Transactional
class EasyLogEventListenerTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP   = "/easycore/test/event/logger/easycore-easyeventlogger-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/event/logger/easycore-easyeventlogger-integration-test-cleanup.impex";

    @Resource
    private EasyLogEventListener easyLogEventListener;

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // -----------------------------------------------------------------------
    // Log-type configurations shared by both scenario groups
    // -----------------------------------------------------------------------

    /**
     * Returns (description, Consumer<EasyLogEvent>) pairs covering the four
     * ways a log entry can be populated: message / warning / warning+exception / exception.
     */
    static Stream<Arguments> logTypeCases() {
        return Stream.of(
                arguments("message only",
                        (Consumer<EasyLogEvent>) e -> e.setMessage("Test Message")),
                arguments("warning only",
                        (Consumer<EasyLogEvent>) e -> e.setWarning("Warning Message")),
                arguments("warning + exception",
                        (Consumer<EasyLogEvent>) e -> {
                            e.setWarning("Warning Message");
                            e.setException(new EasyCoreException("Test Exception Message"));
                        }),
                arguments("exception only",
                        (Consumer<EasyLogEvent>) e -> e.setException(new EasyCoreException("Test Exception Message")))
        );
    }

    // -----------------------------------------------------------------------
    // Group 1: VALIDATION task (no task items on the local event)
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "onEvent to local event [{0}]")
    @MethodSource("logTypeCases")
    void onEvent_validationTask_logsAttachedToLocalEvent(String description, Consumer<EasyLogEvent> logSetter) {
        final String code = "000020JB-0";

        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.VALIDATION);
        logSetter.accept(logEvent);

        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);
        assertNotNull(localEvent.getTasks(),   "tasks must not be null");
        assertTrue(localEvent.getTasks().isEmpty(), "VALIDATION task type must not create task items");
        assertNotNull(localEvent.getLogs(),    "logs must not be null");
    }

    // -----------------------------------------------------------------------
    // Group 2: EXTENSIONCOPY task (task items are created on the local event)
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "onEvent to task [{0}]")
    @MethodSource("logTypeCases")
    void onEvent_extensionCopyTask_logsAttachedToTaskItem(String description, Consumer<EasyLogEvent> logSetter) {
        final String code = "000020JC-0";

        EasyLogEvent logEvent = new EasyLogEvent();
        logEvent.setEventId(code);
        logEvent.setTask(EasyExtensionTaskType.EXTENSIONCOPY);
        logSetter.accept(logEvent);

        easyLogEventListener.onEvent(logEvent);

        EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(code);
        assertNotNull(localEvent.getTasks(), "tasks must not be null");
        assertFalse(localEvent.getTasks().isEmpty(), "EXTENSIONCOPY task type must create task items");
        assertNotNull(localEvent.getTasks().iterator().next(),          "task item must not be null");
        assertNotNull(localEvent.getTasks().iterator().next().getLogs(), "task item logs must not be null");
    }
}