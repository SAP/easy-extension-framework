package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@IntegrationTest
@Transactional
class EventLogDataConverterIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP   = "/easycore/test/eventlogdatapopulator/populate/integrationtest/success/easycore-eventlogdatapopulator-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/eventlogdatapopulator/populate/integrationtest/success/easycore-eventlogdatapopulator-integration-test-cleanup.impex";

    /** Event code set up by the fixture. */
    private static final String EVENT_CODE = "000020JD";

    @Resource
    private Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter;

    @Resource
    private EasyEventService easyEventService;

    @Resource
    private ImportService importService;

    // Shared converted result – loaded once per test inside setUp so each test
    // gets a fresh conversion on a clean transaction.
    private EasyEventLogData result;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
        EasyEventModel event = easyEventService.getEventForCode(EVENT_CODE);
        assertNotNull(event, "Fixture event must exist");
        result = eventLogDataConverter.convert(event);
        assertNotNull(result, "Converted result must not be null");
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // -----------------------------------------------------------------------
    // Progress percentage
    // -----------------------------------------------------------------------

    @Test
    void convert_returnsPopulatedLogDataWithExpectedProgress() {
        // 4 completed nodes out of 5 expected (clusterSizeOnEventCreation=5) → 400/5 = 80%
        assertEquals(80, result.getProgressPercentage());
    }

    // -----------------------------------------------------------------------
    // Scalar fields – parameterized over all expected non-null string values
    // -----------------------------------------------------------------------

    static Stream<Arguments> scalarFieldCases() {
        return Stream.of(
                arguments("eventId",           (Function<EasyEventLogData, Object>) EasyEventLogData::getEventId,           EVENT_CODE),
                arguments("type",              (Function<EasyEventLogData, Object>) EasyEventLogData::getType,              "INSTALL_EXTENSION"),
                arguments("repository",        (Function<EasyEventLogData, Object>) EasyEventLogData::getRepository,        "easy-test-repository"),
                arguments("extensionId",       (Function<EasyEventLogData, Object>) EasyEventLogData::getExtensionId,       "demo"),
                arguments("extensionVersion",  (Function<EasyEventLogData, Object>) EasyEventLogData::getExtensionVersion,  "0.1.0"),
                arguments("repositoryRevision",(Function<EasyEventLogData, Object>) EasyEventLogData::getRepositoryRevision,"91225b7"),
                arguments("masterNodeId",      (Function<EasyEventLogData, Object>) EasyEventLogData::getMasterNodeId,      "3"),
                arguments("masterNodeType",    (Function<EasyEventLogData, Object>) EasyEventLogData::getMasterNodeType,    "backoffice"),
                arguments("userId",            (Function<EasyEventLogData, Object>) EasyEventLogData::getUserId,            "admin"),
                arguments("status",            (Function<EasyEventLogData, Object>) EasyEventLogData::getStatus,            "RUNNING")
        );
    }

    @ParameterizedTest(name = "convert populates field [{0}]")
    @MethodSource("scalarFieldCases")
    void convert_populatesScalarField(String fieldName, Function<EasyEventLogData, Object> getter, Object expectedValue) {
        assertEquals(expectedValue, getter.apply(result),
                () -> "Field '" + fieldName + "' must equal '" + expectedValue + "'");
    }

    // -----------------------------------------------------------------------
    // Date fields
    // -----------------------------------------------------------------------

    @Test
    void convert_startedAt_isNotNull() {
        assertNotNull(result.getStartedAt(), "startedAt must be populated from event.start");
    }

    @Test
    void convert_finishedAt_isNullWhenEventHasNoEndDate() {
        // The fixture does not set an end date on the global event
        assertNull(result.getFinishedAt(), "finishedAt must be null when event has no end date");
    }

    // -----------------------------------------------------------------------
    // Cluster log data structure
    // -----------------------------------------------------------------------

    @Test
    void convert_clusterLogData_isNotNullAndNotEmpty() {
        assertNotNull(result.getClusterLogData(), "clusterLogData must not be null");
        assertFalse(result.getClusterLogData().isEmpty(), "clusterLogData must not be empty");
    }

    @Test
    void convert_clusterLogData_containsAllFourNodeTypes() {
        // Fixture creates local events for: backgroundProcessing, backoffice, api, accstorefront
        Set<String> expectedNodeTypes = Set.of("backgroundProcessing", "backoffice", "api", "accstorefront");
        assertTrue(result.getClusterLogData().keySet().containsAll(expectedNodeTypes),
                () -> "clusterLogData keys must contain all node types; actual: " + result.getClusterLogData().keySet());
    }

    @Test
    void convert_clusterLogData_eachEntryHasAtLeastOneLocalEvent() {
        result.getClusterLogData().forEach((nodeType, entries) ->
                assertFalse(entries.isEmpty(),
                        () -> "Node type '" + nodeType + "' must have at least one local event log entry"));
    }

    @Test
    void convert_clusterLogData_localEventEntriesHaveRequiredFields() {
        result.getClusterLogData().forEach((nodeType, entries) ->
                entries.forEach(entry -> assertAll("LocalEventLogData for node " + nodeType,
                        () -> assertNotNull(entry.getLocalEventId(), "localEventId must not be null"),
                        () -> assertNotNull(entry.getNodeId(),       "nodeId must not be null"),
                        () -> assertNotNull(entry.getNodeType(),     "nodeType must not be null"),
                        () -> assertNotNull(entry.getNodeName(),     "nodeName must not be null"),
                        () -> assertNotNull(entry.getStartedAt(),    "startedAt must not be null"),
                        () -> assertNotNull(entry.getStatus(),       "status must not be null"),
                        () -> assertNotNull(entry.getLogs(),         "logs map must not be null")
                ))
        );
    }

    @Test
    void convert_clusterLogData_backgroundProcessingNode_hasSevenTasks() {
        // Fixture inserts 7 tasks for local event 000020JD-1 (backgroundProcessing)
        List<EasyLocalEventLogData> bgpEntries = result.getClusterLogData().get("backgroundProcessing");
        assertNotNull(bgpEntries, "backgroundProcessing entries must exist");
        assertFalse(bgpEntries.isEmpty());
        assertEquals(7, bgpEntries.getFirst().getLogs().size(),
                "backgroundProcessing local event must have 7 task log entries");
    }
}