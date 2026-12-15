package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.apache.commons.lang3.time.FastDateFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.text.ParseException;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@UnitTest
class EasyLocalEventEndTimeAttributeHandlerTest {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    private EasyLocalEventEndTimeAttributeHandler handler;

    @BeforeEach
    void setUp() {
        handler = new EasyLocalEventEndTimeAttributeHandler();
    }

    // ── get(): event status → expected end time ───────────────────────────────
    // Tasks: task1 ends at 09:00:51, task2 ends at 09:00:50.
    // When status is RUNNING the handler returns null.
    // For all terminal statuses it returns the max task end time (09:00:51).

    static Stream<Arguments> eventStatusCases() throws ParseException {
        final Date laterTime  = DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00");
        final Date earlierTime = DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00");

        return Stream.of(
                Arguments.of("SUCCESS → max end time", EasyEventStatusType.SUCCESS, laterTime,   earlierTime, laterTime),
                Arguments.of("WARNING → max end time", EasyEventStatusType.WARNING, laterTime,   earlierTime, laterTime),
                Arguments.of("FAILED  → max end time", EasyEventStatusType.FAILED,  laterTime,   earlierTime, laterTime),
                Arguments.of("RUNNING → null",         EasyEventStatusType.RUNNING, laterTime,   earlierTime, null)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("eventStatusCases")
    void get_returnsExpectedEndTime(final String label,
            final EasyEventStatusType status,
            final Date task1EndTime,
            final Date task2EndTime,
            final Date expectedEndTime) {

        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getStatus()).willReturn(status);

        final EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        final EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        given(localEvent.getTasks()).willReturn(List.of(task1, task2));
        given(task1.getEndTime()).willReturn(task1EndTime);
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getEndTime()).willReturn(task2EndTime);
        given(task2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        final Date result = handler.get(localEvent);

        if (expectedEndTime == null) {
            assertNull(result, label);
        } else {
            assertEquals(expectedEndTime, result, label);
        }
    }

}