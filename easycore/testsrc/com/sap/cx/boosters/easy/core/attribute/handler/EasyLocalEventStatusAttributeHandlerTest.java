package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easy.core.enums.EasyEventStatusType.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@UnitTest
class EasyLocalEventStatusAttributeHandlerTest {

    private EasyLocalEventStatusAttributeHandler handler;

    @BeforeEach
    void setUp() {
        handler = new EasyLocalEventStatusAttributeHandler();
    }

    // ── get(): task statuses → consolidated event status ─────────────────────
    // Priority:  RUNNING > FAILED > WARNING > all-SUCCESS → SUCCESS

    static Stream<Arguments> consolidatedStatusCases() {
        return Stream.of(
                Arguments.of("all SUCCESS → SUCCESS",
                        List.of(SUCCESS, SUCCESS),
                        SUCCESS),
                Arguments.of("RUNNING present → RUNNING (overrides all others)",
                        List.of(RUNNING, WARNING, FAILED, SUCCESS),
                        RUNNING),
                Arguments.of("WARNING present, no RUNNING/FAILED → WARNING",
                        List.of(SUCCESS, WARNING, SUCCESS, SUCCESS),
                        WARNING),
                Arguments.of("FAILED present, no RUNNING → FAILED (overrides WARNING)",
                        List.of(SUCCESS, WARNING, FAILED, SUCCESS),
                        FAILED)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("consolidatedStatusCases")
    void get_returnsConsolidatedStatus(final String label,
            final List<EasyEventStatusType> taskStatuses,
            final EasyEventStatusType expectedStatus) {

        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);

        final List<EasyExtensionTaskModel> tasks = taskStatuses.stream()
                .map(status -> {
                    final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
                    given(task.getStatus()).willReturn(status);
                    return task;
                })
                .toList();
        given(localEvent.getTasks()).willReturn(tasks);

        assertEquals(expectedStatus, handler.get(localEvent), label);
    }

    // ── get(): extension event with no tasks → RUNNING ────────────────────────

    @Test
    void get_extensionEvent_noTasks_returnsRunning() {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getTasks()).willReturn(Collections.emptyList());

        assertEquals(RUNNING, handler.get(localEvent));
    }

    // ── get(): extension event with RUNNING tasks and logs set ────────────────
    // When all task statuses resolve to RUNNING but logs are present,
    // the handler delegates to getEventStatusForRepositoryEvent (log-based path).
    // With valid logs containing a SUCCESS entry the result is SUCCESS.

    @Test
    void get_extensionEvent_runningTasksWithLogs_delegatesToLogBasedStatus() {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);

        final EasyExtensionTaskModel runningTask = mock(EasyExtensionTaskModel.class);
        given(runningTask.getStatus()).willReturn(RUNNING);
        given(localEvent.getTasks()).willReturn(List.of(runningTask));

        // logs present with a SUCCESS entry → log-based path returns SUCCESS
        final String logs = "{\"GENERIC\":{\"status\":\"SUCCESS\"}}";
        given(localEvent.getLogs()).willReturn(logs);

        assertEquals(SUCCESS, handler.get(localEvent));
    }

    // ── get(): UPDATE_REPOSITORY event ────────────────────────────────────────

    @Test
    void get_repositoryEvent_noLogs_returnsRunning() {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getLogs()).willReturn(null);

        assertEquals(RUNNING, handler.get(localEvent));
    }

    // ── get(): UPDATE_REPOSITORY – valid JSON logs → consolidated status ──────

    static Stream<Arguments> repositoryEventLogCases() {
        return Stream.of(
                Arguments.of("all SUCCESS in logs → SUCCESS",
                        "{\"GENERIC\":{\"status\":\"SUCCESS\"},\"EASYTYPE\":{\"status\":\"SUCCESS\"}}",
                        SUCCESS),
                Arguments.of("RUNNING in logs → RUNNING",
                        "{\"GENERIC\":{\"status\":\"RUNNING\"}}",
                        RUNNING),
                Arguments.of("FAILED in logs → FAILED",
                        "{\"GENERIC\":{\"status\":\"SUCCESS\"},\"EASYTYPE\":{\"status\":\"FAILED\"}}",
                        FAILED),
                Arguments.of("WARNING in logs, no RUNNING/FAILED → WARNING",
                        "{\"GENERIC\":{\"status\":\"WARNING\"}}",
                        WARNING)
        );
    }

    @ParameterizedTest(name = "[{index}] UPDATE_REPOSITORY: {0}")
    @MethodSource("repositoryEventLogCases")
    void get_repositoryEvent_withValidLogs_returnsConsolidatedStatus(final String label,
            final String logs,
            final EasyEventStatusType expectedStatus) {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getLogs()).willReturn(logs);

        assertEquals(expectedStatus, handler.get(localEvent), label);
    }

    // ── get(): UPDATE_REPOSITORY – invalid JSON logs → FAILED ─────────────────

    @Test
    void get_repositoryEvent_invalidJsonLogs_returnsFailed() {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getLogs()).willReturn("{ not valid json }");

        assertEquals(FAILED, handler.get(localEvent));
    }

    // ── set(): always throws UnsupportedOperationException ───────────────────

    @Test
    void set_throwsUnsupportedOperationException() {
        assertThrows(UnsupportedOperationException.class,
                () -> handler.set(mock(EasyLocalEventModel.class), SUCCESS));
    }
}