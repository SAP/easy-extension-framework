package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@IntegrationTest
@Transactional
class EasyLoggerIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String EVENT_ID        = "000020JB-0";
    private static final String GLOBAL_EVENT_ID = "000020JB";

    private static final String IMPEX_SETUP   = "/easycore/test/event/logger/easycore-easyeventlogger-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/event/logger/easycore-easyeventlogger-integration-test-cleanup.impex";

    @Resource
    private EasyLogger easyLogger;

    @Resource
    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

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
    // Parameterized: logStart + optional extra log call → expected status
    // -----------------------------------------------------------------------

    /**
     * Each case: (description, extra log action after logStart, expected status).
     * The extra action receives (logger, event) and may be a no-op.
     */
    static Stream<Arguments> logActionCases() {
        return Stream.of(
                arguments("logStart only → RUNNING",
                        (BiConsumer<EasyLogger, EasyLocalEventModel>)
                                (logger, e) -> { /* no extra call */ },
                        EasyEventStatusType.RUNNING),
                arguments("logMessage → RUNNING",
                        (BiConsumer<EasyLogger, EasyLocalEventModel>)
                                (logger, e) -> logger.logMessage(e, EasyExtensionTaskType.UPDATEREPOSITORY, "Test log message"),
                        EasyEventStatusType.RUNNING),
                arguments("logWarning → WARNING",
                        (BiConsumer<EasyLogger, EasyLocalEventModel>)
                                (logger, e) -> logger.logWarning(e, EasyExtensionTaskType.UPDATEREPOSITORY, "Test warning"),
                        EasyEventStatusType.WARNING),
                arguments("logError → FAILED",
                        (BiConsumer<EasyLogger, EasyLocalEventModel>)
                                (logger, e) -> logger.logError(e, EasyExtensionTaskType.UPDATEREPOSITORY, new Exception("Test exception")),
                        EasyEventStatusType.FAILED),
                arguments("logEnd → SUCCESS",
                        (BiConsumer<EasyLogger, EasyLocalEventModel>)
                                (logger, e) -> logger.logEnd(e, EasyExtensionTaskType.UPDATEREPOSITORY),
                        EasyEventStatusType.SUCCESS)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("logActionCases")
    void logAction_persistsExpectedStatus(
            String description,
            BiConsumer<EasyLogger, EasyLocalEventModel> extraLogAction,
            EasyEventStatusType expectedStatus) {

        EasyLocalEventModel event = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, EVENT_ID)).getFirst();

        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        extraLogAction.accept(easyLogger, event);

        List<EasyLocalEventModel> localEvents = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, EVENT_ID));

        assertNotNull(localEvents);
        assertFalse(localEvents.isEmpty());
        assertEquals(1, localEvents.size());
        assertEquals(expectedStatus, localEvents.getFirst().getStatus(),
                () -> "Expected status " + expectedStatus + " after: " + description);
    }

    // -----------------------------------------------------------------------
    // getLogsForEvent – distinct scenario: reads aggregated log data for the
    // global event and checks the consolidated status string
    // -----------------------------------------------------------------------

    @Test
    void getLogsForEvent_afterStartAndEnd_returnsSuccessStatus() {
        EasyLocalEventModel event = easyLocalEventGenericDao
                .find(Map.of(EasyLocalEventModel.CODE, EVENT_ID)).getFirst();

        easyLogger.logStart(event, EasyExtensionTaskType.UPDATEREPOSITORY);
        easyLogger.logEnd(event, EasyExtensionTaskType.UPDATEREPOSITORY);

        EasyEventLogData logs = easyLogger.getLogsForEvent(GLOBAL_EVENT_ID);

        assertNotNull(logs);
        assertEquals(EasyEventStatusType.SUCCESS.getCode(), logs.getStatus());
    }

}