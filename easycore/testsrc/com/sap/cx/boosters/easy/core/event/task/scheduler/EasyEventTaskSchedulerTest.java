package com.sap.cx.boosters.easy.core.event.task.scheduler;

import com.sap.cx.boosters.easy.core.event.task.scheduler.impl.DefaultEasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.sql.Date;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyEventTaskSchedulerTest {

    @InjectMocks
    private EasyEventTaskScheduler easyEventTaskScheduler;

    @Mock
    private ModelService modelService;

    @Mock
    private TaskService taskService;

    @Mock
    private TaskModel task;

    @Before
    public void setUp() throws Exception {
        easyEventTaskScheduler = new DefaultEasyEventTaskScheduler();
        openMocks(this).close();
        when(modelService.create(TaskModel.class)).thenReturn(task);
    }

    @Test
    public void testSchedule() {
        EasyEventModel easyEvent = mock(EasyEventModel.class);
        easyEventTaskScheduler.schedule(easyEvent);
        verify(task, atMostOnce()).setContextItem(easyEvent);
        verify(task, atMostOnce()).setExecutionDate(any(Date.class));
        verify(task, atMostOnce()).setRunnerBean("easyEventTaskRunner");
        verify(task, atMostOnce()).setNodeGroup("backgroundProcessing");
        verify(taskService, atMostOnce()).scheduleTask(task);
    }
}