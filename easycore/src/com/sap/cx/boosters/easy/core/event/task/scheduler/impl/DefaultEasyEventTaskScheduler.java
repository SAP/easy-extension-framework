package com.sap.cx.boosters.easy.core.event.task.scheduler.impl;

import com.sap.cx.boosters.easy.core.event.EasyInstallerEvent;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.task.TaskModel;
import de.hybris.platform.task.TaskService;

import java.util.Date;

public class DefaultEasyEventTaskScheduler implements EasyEventTaskScheduler {

    private TaskService taskService;

    private ModelService modelService;

    private String easyEventTaskRunnerBeanId;

    private String masterNodeGroup;

    private boolean legacyProcessingMode;

    private EventService eventService;

    @Override
    public void schedule(final EasyEventModel easyEvent) {
        if(legacyProcessingMode){
            final EasyInstallerEvent easyInstallerEvent = new EasyInstallerEvent(masterNodeGroup, easyEvent.getCode());
            eventService.publishEvent(easyInstallerEvent);
        }else {
            final TaskModel task = modelService.create(TaskModel.class);
            task.setContextItem(easyEvent);
            task.setExecutionDate(new Date());
            task.setRunnerBean(easyEventTaskRunnerBeanId);
            task.setNodeGroup(masterNodeGroup);
            taskService.scheduleTask(task);
        }
    }

    public void setTaskService(final TaskService taskService) {
        this.taskService = taskService;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyEventTaskRunnerBeanId(final String easyEventTaskRunnerBeanId) {
        this.easyEventTaskRunnerBeanId = easyEventTaskRunnerBeanId;
    }

    public void setMasterNodeGroup(final String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }

    public void setLegacyProcessingMode(final boolean legacyProcessingMode) {
        this.legacyProcessingMode = legacyProcessingMode;
    }

    public void setEventService(final EventService eventService) {
        this.eventService = eventService;
    }
}
