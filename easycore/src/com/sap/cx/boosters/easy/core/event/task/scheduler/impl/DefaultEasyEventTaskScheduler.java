package com.sap.cx.boosters.easy.core.event.task.scheduler.impl;

import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskService;

import java.util.Date;

public class DefaultEasyEventTaskScheduler implements EasyEventTaskScheduler {

    private TaskService taskService;

    private ModelService modelService;

    @Override
    public void schedule(EasyEventModel easyEvent) {
            TaskModel task = modelService.create(TaskModel.class);
            task.setContextItem(easyEvent);
            task.setExecutionDate(new Date());
            task.setRunnerBean("easyEventTaskRunner");
            task.setNodeGroup("backgroundProcessing");
            taskService.scheduleTask(task);
    }


    public void setTaskService(TaskService taskService) {
        this.taskService = taskService;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }
}
