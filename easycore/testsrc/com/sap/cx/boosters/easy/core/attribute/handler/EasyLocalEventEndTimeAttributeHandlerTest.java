package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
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
public class EasyLocalEventEndTimeAttributeHandlerTest {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @InjectMocks
    private DynamicAttributeHandler<Date, EasyLocalEventModel> easyLocalEventEndTimeAttributeHandler;

    @Before
    public void setUp() throws Exception {
        easyLocalEventEndTimeAttributeHandler = new EasyLocalEventEndTimeAttributeHandler();
        openMocks(this).close();
    }

    @Test
    public void get() throws Exception {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        given(localEvent.getTasks()).willReturn(List.of(task1, task2));
        given(task1.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(task2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertEquals(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"), easyLocalEventEndTimeAttributeHandler.get(localEvent));
    }

    @Test
    public void getEventStatusRunning() throws Exception {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getStatus()).willReturn(EasyEventStatusType.RUNNING);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        given(localEvent.getTasks()).willReturn(List.of(task1, task2));
        given(task1.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(task2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertNull(easyLocalEventEndTimeAttributeHandler.get(localEvent));
    }

    @Test
    public void getEventStatusWarning() throws Exception {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getStatus()).willReturn(EasyEventStatusType.WARNING);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        given(localEvent.getTasks()).willReturn(List.of(task1, task2));
        given(task1.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(task2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertEquals(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"), easyLocalEventEndTimeAttributeHandler.get(localEvent));
    }

    @Test
    public void getEventStatusFailed() throws Exception {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(localEvent.getGlobalEvent()).willReturn(globalEvent);
        given(localEvent.getStatus()).willReturn(EasyEventStatusType.FAILED);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        given(localEvent.getTasks()).willReturn(List.of(task1, task2));
        given(task1.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"));
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getEndTime()).willReturn(DATE_FORMAT.parse("2023-07-04T09:00:50.934+00:00"));
        given(task2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        assertEquals(DATE_FORMAT.parse("2023-07-04T09:00:51.934+00:00"), easyLocalEventEndTimeAttributeHandler.get(localEvent));
    }

}