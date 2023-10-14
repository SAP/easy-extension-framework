package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;

import java.util.Collection;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyEventApplicableTasksHandlerTest {

    @InjectMocks
    private DynamicAttributeHandler<Collection<String>, EasyLocalEventModel> handler;

    @Before
    public void setUp() throws Exception {
        handler = new EasyEventApplicableTasksHandler();
        openMocks(this).close();
    }

    @Test
    public void getNoTasks() {
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        Collection<String> applicableTasks = handler.get(localEvent);
        assertNotNull(localEvent.getTasks());
        assertTrue(applicableTasks.isEmpty());
    }

    @Test
    public void getWithTasks() {
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        doReturn(EasyExtensionTaskType.EXTENSIONCOPY).when(task1).getType();
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        doReturn(EasyExtensionTaskType.LOADPROPERTIES).when(task2).getType();
        doReturn(List.of(task1, task2)).when(localEvent).getTasks();
        Collection<String> applicableTasks = handler.get(localEvent);
        assertNotNull(localEvent.getTasks());
        assertFalse(applicableTasks.isEmpty());
        assertEquals(2, applicableTasks.size());
    }

}