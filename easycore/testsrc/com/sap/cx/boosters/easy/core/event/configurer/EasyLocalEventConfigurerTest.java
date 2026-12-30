package com.sap.cx.boosters.easy.core.event.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.impl.DefaultEasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
class EasyLocalEventConfigurerTest {

    @InjectMocks
    private DefaultEasyLocalEventConfigurer easyLocalEventConfigurer;

    @Mock
    private ClusterService clusterService;

    @BeforeEach
    void setUp() {
        easyLocalEventConfigurer.setMasterNodeGroup("backgroundProcessing");
    }

    // -----------------------------------------------------------------------
    // Validation guards
    // -----------------------------------------------------------------------

    static Stream<Arguments> invalidLocalEventCases() {
        // case: no global event
        EasyLocalEventModel noGlobal = new EasyLocalEventModel();

        // case: global event has no type (type == null → falls into else → UnsupportedOperationException)
        EasyEventModel globalNoType = mock(EasyEventModel.class);
        // getMasterNodeType() must not be null so preConfigure can proceed past the NPE guard
        doReturn("backgroundProcessing").when(globalNoType).getMasterNodeType();
        EasyLocalEventModel noType = new EasyLocalEventModel();
        noType.setGlobalEvent(globalNoType);

        // case: global event has unknown type
        EasyEventModel globalUnknownType = mock(EasyEventModel.class);
        EasyEventTypeEnum unknownType = mock(EasyEventTypeEnum.class);
        doReturn("local").when(globalUnknownType).getMasterNodeType();
        doReturn("000001").when(globalUnknownType).getCode();
        doReturn(unknownType).when(globalUnknownType).getType();
        EasyLocalEventModel unknownTypeEvent = new EasyLocalEventModel();
        unknownTypeEvent.setGlobalEvent(globalUnknownType);

        return Stream.of(
                arguments("null local event",             null,             IllegalArgumentException.class),
                arguments("no global event",              noGlobal,         IllegalArgumentException.class),
                arguments("global event type is null",    noType,           UnsupportedOperationException.class),
                arguments("global event has unknown type", unknownTypeEvent, UnsupportedOperationException.class)
        );
    }

    @ParameterizedTest(name = "configure({0}) throws {2}")
    @MethodSource("invalidLocalEventCases")
    void configure_invalidInput_throwsExpectedException(
            String description,
            EasyLocalEventModel localEvent,
            Class<? extends RuntimeException> expectedException) {

        // Only stub clusterService for cases that actually reach preConfigure
        // (null event and no-global-event cases throw before preConfigure is called)
        if (localEvent != null && localEvent.getGlobalEvent() != null) {
            doReturn(false).when(clusterService).isClusteringEnabled();
        }
        assertThrows(expectedException, () -> easyLocalEventConfigurer.configure(localEvent));
    }

    // -----------------------------------------------------------------------
    // Happy path: all four event types × four deployment modes
    // (local | init | cluster-master | cluster-non-master)
    // preConfigure() drives code/nodeId/nodeType — type handlers are no-ops.
    // -----------------------------------------------------------------------

    static Stream<Arguments> configureSuccessCases() {
        return Stream.of(
                // ── local (clustering disabled, not init) ────────────────────────────
                arguments("UPDATE_REPOSITORY local",        EasyEventTypeEnum.UPDATE_REPOSITORY,   false, false, 0, List.of(), "000001-0", "0", "local"),
                arguments("INSTALL local",                  EasyEventTypeEnum.INSTALL_EXTENSION,   false, false, 0, List.of(), "000001-0", "0", "local"),
                arguments("REINSTALL local",                EasyEventTypeEnum.REINSTALL_EXTENSION, false, false, 0, List.of(), "000001-0", "0", "local"),
                arguments("UNINSTALL local",                EasyEventTypeEnum.UNINSTALL_EXTENSION, false, false, 0, List.of(), "000001-0", "0", "local"),

                // ── init (clustering disabled, event triggered during system init) ───
                arguments("UPDATE_REPOSITORY init",        EasyEventTypeEnum.UPDATE_REPOSITORY,   false, true, 0, List.of(), "000001-0", "0", "init"),
                arguments("INSTALL init",                  EasyEventTypeEnum.INSTALL_EXTENSION,   false, true, 0, List.of(), "000001-0", "0", "init"),
                arguments("REINSTALL init",                EasyEventTypeEnum.REINSTALL_EXTENSION, false, true, 0, List.of(), "000001-0", "0", "init"),
                arguments("UNINSTALL init",                EasyEventTypeEnum.UNINSTALL_EXTENSION, false, true, 0, List.of(), "000001-0", "0", "init"),

                // ── cluster, current node IS the master node ─────────────────────────
                arguments("UPDATE_REPOSITORY cluster-master",  EasyEventTypeEnum.UPDATE_REPOSITORY,   true, false, 3, List.of("integration", "backgroundProcessing"), "000001-3", "3", "backgroundProcessing"),
                arguments("INSTALL cluster-master",            EasyEventTypeEnum.INSTALL_EXTENSION,   true, false, 3, List.of("integration", "backgroundProcessing"), "000001-3", "3", "backgroundProcessing"),
                arguments("REINSTALL cluster-master",          EasyEventTypeEnum.REINSTALL_EXTENSION, true, false, 3, List.of("integration", "backgroundProcessing"), "000001-3", "3", "backgroundProcessing"),
                arguments("UNINSTALL cluster-master",          EasyEventTypeEnum.UNINSTALL_EXTENSION, true, false, 3, List.of("integration", "backgroundProcessing"), "000001-3", "3", "backgroundProcessing"),

                // ── cluster, current node is NOT the master node ─────────────────────
                arguments("UPDATE_REPOSITORY cluster-non-master",  EasyEventTypeEnum.UPDATE_REPOSITORY,   true, false, 1, List.of("api"), "000001-1", "1", "api"),
                arguments("INSTALL cluster-non-master",            EasyEventTypeEnum.INSTALL_EXTENSION,   true, false, 1, List.of("api"), "000001-1", "1", "api"),
                arguments("REINSTALL cluster-non-master",          EasyEventTypeEnum.REINSTALL_EXTENSION, true, false, 1, List.of("api"), "000001-1", "1", "api"),
                arguments("UNINSTALL cluster-non-master",          EasyEventTypeEnum.UNINSTALL_EXTENSION, true, false, 1, List.of("api"), "000001-1", "1", "api")
        );
    }

    @ParameterizedTest(name = "configure [{0}] → code={7}, nodeId={8}, nodeType={9}")
    @MethodSource("configureSuccessCases")
    void configure_validEvent_setsExpectedLocalEventFields(
            String description,
            EasyEventTypeEnum eventType,
            boolean clusteringEnabled,
            boolean isInit,
            int clusterId,
            List<String> clusterGroups,
            String expectedCode,
            String expectedNodeId,
            String expectedNodeType) {

        EasyEventModel globalEvent = mock(EasyEventModel.class);
        doReturn("000001").when(globalEvent).getCode();
        doReturn(eventType).when(globalEvent).getType();

        if (clusteringEnabled) {
            doReturn(clusterId).when(clusterService).getClusterId();
            doReturn(clusterGroups).when(clusterService).getClusterGroups();
        } else {
            doReturn(isInit).when(globalEvent).getInit();
        }
        doReturn(clusteringEnabled).when(clusterService).isClusteringEnabled();

        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);

        easyLocalEventConfigurer.configure(localEvent);

        assertAll(
                () -> assertEquals(expectedCode,     localEvent.getCode(),     "code"),
                () -> assertEquals(expectedNodeId,   localEvent.getNodeId(),   "nodeId"),
                () -> assertEquals(expectedNodeType, localEvent.getNodeType(), "nodeType")
        );
    }
}
