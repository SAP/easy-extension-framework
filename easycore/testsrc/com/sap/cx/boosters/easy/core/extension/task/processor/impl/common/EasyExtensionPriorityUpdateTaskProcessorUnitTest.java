/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.mockito.Mockito.*;

@UnitTest
class EasyExtensionPriorityUpdateTaskProcessorUnitTest {

    @InjectMocks
    private EasyExtensionPriorityUpdateTaskProcessor processor;

    @Mock
    private EasyExtensionDao easyExtensionGenericDao;
    @Mock
    private ModelService modelService;

    private EasyExtensionTaskModel task;
    private EasyExtensionModel extension;

    @BeforeEach
    void setUp() throws Exception {
        processor = new EasyExtensionPriorityUpdateTaskProcessor();
        MockitoAnnotations.openMocks(this).close();

        extension = mock(EasyExtensionModel.class);
        task = mock(EasyExtensionTaskModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        EasyEventModel globalEvent = mock(EasyEventModel.class);

        when(task.getLocalEvent()).thenReturn(localEvent);
        when(localEvent.getGlobalEvent()).thenReturn(globalEvent);
        when(globalEvent.getExtension()).thenReturn(extension);
        when(task.getType()).thenReturn(EasyExtensionTaskType.VERSIONUPDATE);
    }

    @Test
    void processTask_installEvent_notYetInstalled_priorityLeZero_setsPriorityTo100() {
        when(task.getLocalEvent().getGlobalEvent().getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        when(extension.getInstalled()).thenReturn(false);
        when(extension.getPriority()).thenReturn(0);

        processor.processTask(task);

        verify(extension).setPriority(100);
        verify(modelService).save(extension);
    }

    @Test
    void processTask_installEvent_notYetInstalled_priorityNegative_setsPriorityTo100() {
        when(task.getLocalEvent().getGlobalEvent().getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        when(extension.getInstalled()).thenReturn(false);
        when(extension.getPriority()).thenReturn(-1);

        processor.processTask(task);

        verify(extension).setPriority(100);
        verify(modelService).save(extension);
    }

    @Test
    void processTask_installEvent_notYetInstalled_priorityPositive_setsMaxPlusWith100() {
        when(task.getLocalEvent().getGlobalEvent().getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        when(extension.getInstalled()).thenReturn(false);
        when(extension.getPriority()).thenReturn(200);
        when(easyExtensionGenericDao.getMaxPriority()).thenReturn(300);

        processor.processTask(task);

        verify(extension).setPriority(400);
        verify(modelService).save(extension);
    }

    @Test
    void processTask_installEvent_alreadyInstalled_doesNotChangePriority() {
        when(task.getLocalEvent().getGlobalEvent().getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        when(extension.getInstalled()).thenReturn(true);

        processor.processTask(task);

        verify(extension, never()).setPriority(anyInt());
        verify(modelService, never()).save(any());
    }

    @ParameterizedTest(name = "event type {0} does not update priority")
    @EnumSource(value = EasyEventTypeEnum.class, names = {"REINSTALL_EXTENSION", "UNINSTALL_EXTENSION", "UPDATE_REPOSITORY"})
    void processTask_nonInstallEvent_doesNotUpdatePriority(EasyEventTypeEnum type) {
        when(task.getLocalEvent().getGlobalEvent().getType()).thenReturn(type);

        processor.processTask(task);

        verify(extension, never()).setPriority(anyInt());
        verify(modelService, never()).save(any());
    }
}
