package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.MockitoAnnotations;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
class EasyEventApplicableTasksHandlerTest {

    @InjectMocks
    private DynamicAttributeHandler<Collection<String>, EasyLocalEventModel> handler;

    @BeforeEach
    void setUp() throws Exception {
        handler = new EasyEventApplicableTasksHandler();
        MockitoAnnotations.openMocks(this).close();
    }

    @Test
    void get_noTasks_returnsEmptyCollection() {
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        Collection<String> result = handler.get(localEvent);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void get_withTwoTasks_returnsBothTaskTypeCodes() {
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        EasyExtensionTaskModel task1 = mock(EasyExtensionTaskModel.class);
        doReturn(EasyExtensionTaskType.EXTENSIONCOPY).when(task1).getType();
        EasyExtensionTaskModel task2 = mock(EasyExtensionTaskModel.class);
        doReturn(EasyExtensionTaskType.LOADPROPERTIES).when(task2).getType();
        doReturn(List.of(task1, task2)).when(localEvent).getTasks();

        Collection<String> result = handler.get(localEvent);

        assertNotNull(result);
        assertEquals(2, result.size());
    }

    @ParameterizedTest(name = "single task of type {0} returns one-element collection")
    @EnumSource(EasyExtensionTaskType.class)
    void get_singleTaskOfEachType_returnsOneElement(EasyExtensionTaskType type) {
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        doReturn(type).when(task).getType();
        doReturn(List.of(task)).when(localEvent).getTasks();

        Collection<String> result = handler.get(localEvent);

        assertEquals(1, result.size());
        assertTrue(result.contains(type.getCode()));
    }

    @Test
    void set_alwaysThrowsUnsupportedOperationException() {
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        assertThrows(UnsupportedOperationException.class, () -> handler.set(localEvent, List.of()));
    }
}