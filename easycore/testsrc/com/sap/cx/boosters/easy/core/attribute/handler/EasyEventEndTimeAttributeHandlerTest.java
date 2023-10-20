package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.lang3.time.FastDateFormat;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;

import java.util.Date;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyEventEndTimeAttributeHandlerTest {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @InjectMocks
    private DynamicAttributeHandler<Date, EasyEventModel> easyEventEndTimeAttributeHandler;

    @Before
    public void setUp() throws Exception {
        easyEventEndTimeAttributeHandler = new EasyEventEndTimeAttributeHandler();
        openMocks(this).close();
    }

    @Test
    public void get() throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2));
        given(event1.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(event1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event2.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(event2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertEquals(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"), easyEventEndTimeAttributeHandler.get(event));
    }

    @Test
    public void getEventStatusRunning() throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getStatus()).willReturn(EasyEventStatusType.RUNNING);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2));
        given(event1.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(event1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event2.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(event2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertNull(easyEventEndTimeAttributeHandler.get(event));
    }

    @Test
    public void getEventStatusWarning() throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getStatus()).willReturn(EasyEventStatusType.WARNING);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2));
        given(event1.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(event1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event2.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(event2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertEquals(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"), easyEventEndTimeAttributeHandler.get(event));
    }

    @Test
    public void getEventStatusFailed() throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        given(event.getStatus()).willReturn(EasyEventStatusType.FAILED);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2));
        given(event1.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(event1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event2.getEnd()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(event2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertEquals(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"), easyEventEndTimeAttributeHandler.get(event));
    }
}