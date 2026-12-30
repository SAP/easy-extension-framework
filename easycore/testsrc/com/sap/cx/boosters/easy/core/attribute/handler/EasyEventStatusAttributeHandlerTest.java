package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.MockitoAnnotations;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@UnitTest
class EasyEventStatusAttributeHandlerTest {

    @InjectMocks
    private EasyEventStatusAttributeHandler handler;

    @BeforeEach
    void setUp() throws Exception {
        handler = new EasyEventStatusAttributeHandler();
        MockitoAnnotations.openMocks(this).close();
    }

    /**
     * Provides (local-event statuses[], expected aggregate status) tuples.
     * Priority order: RUNNING > FAILED > WARNING > SUCCESS
     */
    static Stream<Arguments> statusAggregationCases() {
        return Stream.of(
            arguments(new EasyEventStatusType[]{EasyEventStatusType.SUCCESS, EasyEventStatusType.SUCCESS},                                                          EasyEventStatusType.SUCCESS),
            arguments(new EasyEventStatusType[]{EasyEventStatusType.RUNNING, EasyEventStatusType.WARNING, EasyEventStatusType.FAILED, EasyEventStatusType.SUCCESS}, EasyEventStatusType.RUNNING),
            arguments(new EasyEventStatusType[]{EasyEventStatusType.SUCCESS, EasyEventStatusType.WARNING, EasyEventStatusType.FAILED, EasyEventStatusType.SUCCESS}, EasyEventStatusType.FAILED),
            arguments(new EasyEventStatusType[]{EasyEventStatusType.SUCCESS, EasyEventStatusType.WARNING, EasyEventStatusType.SUCCESS, EasyEventStatusType.SUCCESS},EasyEventStatusType.WARNING)
        );
    }

    @ParameterizedTest(name = "local statuses {0} → aggregate {1}")
    @MethodSource("statusAggregationCases")
    void get_aggregatesLocalEventStatuses(EasyEventStatusType[] localStatuses, EasyEventStatusType expected) {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getClusterSizeOnEventCreation()).willReturn(localStatuses.length);

        List<EasyLocalEventModel> locals = Stream.of(localStatuses).map(s -> {
            EasyLocalEventModel le = mock(EasyLocalEventModel.class);
            given(le.getStatus()).willReturn(s);
            return le;
        }).toList();
        given(event.getLocalEvents()).willReturn(locals);

        assertEquals(expected, handler.get(event));
    }

    /**
     * Provides (cluster size saved in the event, local-event statuses[], expected aggregate status) tuples.
     */
    static Stream<Arguments> clusterSizeCases() {
        return Stream.of(
            // A node that has just started may only know itself
            arguments(1, new EasyEventStatusType[]{EasyEventStatusType.SUCCESS, EasyEventStatusType.SUCCESS}, EasyEventStatusType.SUCCESS),
            arguments(1, new EasyEventStatusType[]{EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING}, EasyEventStatusType.RUNNING),
            arguments(1, new EasyEventStatusType[]{EasyEventStatusType.SUCCESS, EasyEventStatusType.FAILED},  EasyEventStatusType.FAILED),
            arguments(2, new EasyEventStatusType[]{EasyEventStatusType.SUCCESS},                              EasyEventStatusType.RUNNING)
        );
    }

    @ParameterizedTest(name = "cluster size {0}, local statuses {1} → aggregate {2}")
    @MethodSource("clusterSizeCases")
    void get_comparesLocalEventsWithClusterSize(int clusterSize, EasyEventStatusType[] localStatuses, EasyEventStatusType expected) {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getClusterSizeOnEventCreation()).willReturn(clusterSize);

        List<EasyLocalEventModel> locals = Stream.of(localStatuses).map(s -> {
            EasyLocalEventModel le = mock(EasyLocalEventModel.class);
            given(le.getStatus()).willReturn(s);
            return le;
        }).toList();
        given(event.getLocalEvents()).willReturn(locals);

        assertEquals(expected, handler.get(event));
    }

    @Test
    void get_noLocalEvents_returnsRunning() {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of());

        assertEquals(EasyEventStatusType.RUNNING, handler.get(event));
    }

    @Test
    void get_startupEvent_singleLocalEventSuccess_returnsSuccess() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(localEvent));
        given(event.getStartup()).willReturn(Boolean.TRUE);
        given(event.getClusterSizeOnEventCreation()).willReturn(2);
        given(localEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.SUCCESS, handler.get(event));
    }

    /**
     * Provides (seconds since the only local event of two has ended, its status, expected aggregate status) tuples.
     */
    static Stream<Arguments> repositoryUpdateCases() {
        return Stream.of(
            arguments(1,  EasyEventStatusType.SUCCESS, EasyEventStatusType.RUNNING),
            // The other node is gone. The event must end, or the repository is locked
            arguments(61, EasyEventStatusType.SUCCESS, EasyEventStatusType.WARNING),
            // The other nodes do not get the event then
            arguments(1,  EasyEventStatusType.FAILED,  EasyEventStatusType.FAILED)
        );
    }

    @ParameterizedTest(name = "one of two nodes ended {0} s ago with {1} → aggregate {2}")
    @MethodSource("repositoryUpdateCases")
    void get_repositoryUpdateWaitsForTheOtherNodes(int secondsSinceEnd, EasyEventStatusType localStatus, EasyEventStatusType expected) {
        handler.setNodeStartTimeoutSeconds(60);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getStatus()).willReturn(localStatus);
        given(localEvent.getEnd()).willReturn(Date.from(Instant.now().minusSeconds(secondsSinceEnd)));
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getType()).willReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);
        given(event.getClusterSizeOnEventCreation()).willReturn(2);
        given(event.getLocalEvents()).willReturn(List.of(localEvent));

        assertEquals(expected, handler.get(event));
    }

    @Test
    void get_repositoryUpdateOfAllNodes_returnsSuccess() {
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getType()).willReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);
        given(event.getClusterSizeOnEventCreation()).willReturn(2);
        given(event.getLocalEvents()).willReturn(List.of(localEvent, localEvent));

        assertEquals(EasyEventStatusType.SUCCESS, handler.get(event));
    }

    @Test
    void set_alwaysThrowsUnsupportedOperationException() {
        EasyEventModel event = mock(EasyEventModel.class);
        assertThrows(UnsupportedOperationException.class,
                () -> handler.set(event, EasyEventStatusType.SUCCESS));
    }
}