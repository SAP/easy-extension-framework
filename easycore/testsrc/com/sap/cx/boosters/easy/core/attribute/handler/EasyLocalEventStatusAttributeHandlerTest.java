package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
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
public class EasyLocalEventStatusAttributeHandlerTest {

    @InjectMocks
    private DynamicAttributeHandler<EasyEventStatusType, EasyLocalEventModel> easyLocalEventStatusAttributeHandler;

    @Before
    public void setUp() throws Exception {
        easyLocalEventStatusAttributeHandler = new EasyLocalEventStatusAttributeHandler();
        openMocks(this).close();
    }

    @Test
    public void get() throws Exception {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getGlobalEvent()).willReturn(globalEvent);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        given(apiLocalEvent.getTasks()).willReturn(List.of(task1, task2));
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.SUCCESS, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void getHasRunningTasks() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getGlobalEvent()).willReturn(globalEvent);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task3 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task4 = mock(EasyExtensionTaskModel.class);
        given(apiLocalEvent.getTasks()).willReturn(List.of(task1, task2, task3, task4));
        given(task1.getStatus()).willReturn(EasyEventStatusType.RUNNING);
        given(task2.getStatus()).willReturn(EasyEventStatusType.WARNING);
        given(task3.getStatus()).willReturn(EasyEventStatusType.FAILED);
        given(task4.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.RUNNING, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void getHasWarningTasks() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getGlobalEvent()).willReturn(globalEvent);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task3 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task4 = mock(EasyExtensionTaskModel.class);
        given(apiLocalEvent.getTasks()).willReturn(List.of(task1, task2, task3, task4));
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getStatus()).willReturn(EasyEventStatusType.WARNING);
        given(task3.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task4.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.WARNING, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

    @Test
    public void getHasFailedTasks() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        given(globalEvent.getType()).willReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        EasyLocalEventModel apiLocalEvent = mock(EasyLocalEventModel.class);
        given(apiLocalEvent.getGlobalEvent()).willReturn(globalEvent);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task3 = mock(EasyExtensionTaskModel.class);
        EasyExtensionTaskModel task4 = mock(EasyExtensionTaskModel.class);
        given(apiLocalEvent.getTasks()).willReturn(List.of(task1, task2, task3, task4));
        given(task1.getStatus()).willReturn(EasyEventStatusType.SUCCESS);
        given(task2.getStatus()).willReturn(EasyEventStatusType.WARNING);
        given(task3.getStatus()).willReturn(EasyEventStatusType.FAILED);
        given(task4.getStatus()).willReturn(EasyEventStatusType.SUCCESS);

        assertEquals(EasyEventStatusType.FAILED, easyLocalEventStatusAttributeHandler.get(apiLocalEvent));
    }

}