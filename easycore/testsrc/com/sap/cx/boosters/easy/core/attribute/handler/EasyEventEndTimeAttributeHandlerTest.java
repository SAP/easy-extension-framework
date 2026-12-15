package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.lang3.time.FastDateFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.MockitoAnnotations;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@UnitTest
class EasyEventEndTimeAttributeHandlerTest {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @InjectMocks
    private DynamicAttributeHandler<Date, EasyEventModel> handler;

    @BeforeEach
    void setUp() throws Exception {
        handler = new EasyEventEndTimeAttributeHandler();
        MockitoAnnotations.openMocks(this).close();
    }

    @Test
    void get_statusRunning_returnsNull() throws Exception {
        EasyEventModel event = buildEvent(EasyEventStatusType.RUNNING);
        assertNull(handler.get(event));
    }

    @ParameterizedTest(name = "terminal status {0} returns latest local event end time")
    @EnumSource(value = EasyEventStatusType.class, names = {"SUCCESS", "WARNING", "FAILED"})
    void get_terminalStatus_returnsLatestLocalEventEndTime(EasyEventStatusType status) throws Exception {
        EasyEventModel event = buildEvent(status);
        assertEquals(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"), handler.get(event));
    }

    @Test
    void set_alwaysThrowsUnsupportedOperationException() {
        EasyEventModel event = mock(EasyEventModel.class);
        assertThrows(UnsupportedOperationException.class, () -> handler.set(event, new Date()));
    }

    // ── helper ────────────────────────────────────────────────────────────

    private EasyEventModel buildEvent(EasyEventStatusType status) throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getStatus()).willReturn(status);
        EasyLocalEventModel e1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel e2 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(e1, e2));
        given(e1.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(e1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(e2.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(e2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        return event;
    }
}