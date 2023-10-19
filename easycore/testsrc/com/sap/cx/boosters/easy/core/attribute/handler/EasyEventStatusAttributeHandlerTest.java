package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyEventStatusAttributeHandlerTest {

    @InjectMocks
    private DynamicAttributeHandler<EasyEventStatusType, EasyEventModel> easyEventStatusAttributeHandler;

    @Before
    public void setUp() throws Exception {
        easyEventStatusAttributeHandler = new EasyEventStatusAttributeHandler();
        openMocks(this).close();
    }

    @Test
    public void get() throws Exception {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2));
        given(event.getClusterSizeOnEventCreation()).willReturn(2);
        given(event1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.SUCCESS, easyEventStatusAttributeHandler.get(event));
    }

    @Test
    public void getStartup() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(localEvent));
        given(event.getStartup()).willReturn(Boolean.TRUE);
        given(event.getClusterSizeOnEventCreation()).willReturn(2);
        given(localEvent.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.SUCCESS, easyEventStatusAttributeHandler.get(event));
    }

    @Test
    public void getHasRunningTasks() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event3 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event4 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2, event3, event4));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event1.getStatus()).willReturn(EasyEventStatusType.RUNNING);
        given(event2.getStatus()).willReturn(EasyEventStatusType.WARNING);
        given(event3.getStatus()).willReturn(EasyEventStatusType.FAILED);
        given(event4.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.RUNNING, easyEventStatusAttributeHandler.get(event));
    }

    @Test
    public void getHasWarningTasks() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event3 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event4 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2, event3, event4));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event2.getStatus()).willReturn(EasyEventStatusType.WARNING);
        given(event3.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event4.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.WARNING, easyEventStatusAttributeHandler.get(event));
    }

    @Test
    public void getHasFailedTasks() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyLocalEventModel event1 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event2 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event3 = mock(EasyLocalEventModel.class);
        EasyLocalEventModel event4 = mock(EasyLocalEventModel.class);
        given(event.getLocalEvents()).willReturn(List.of(event1, event2, event3, event4));
        given(event.getClusterSizeOnEventCreation()).willReturn(4);
        given(event1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(event2.getStatus()).willReturn(EasyEventStatusType.WARNING);
        given(event3.getStatus()).willReturn(EasyEventStatusType.FAILED);
        given(event4.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.FAILED, easyEventStatusAttributeHandler.get(event));
    }
}