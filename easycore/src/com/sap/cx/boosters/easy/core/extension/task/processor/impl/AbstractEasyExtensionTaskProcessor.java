/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.session.SessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

/**
 * The abstract implementation of {@link EasyExtensionTaskProcessor} that handles exceptions from an easy extension task
 */
public abstract class AbstractEasyExtensionTaskProcessor implements EasyExtensionTaskProcessor {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    /**
     * The instance of {@link EasyHelper}.
     */
    private EasyHelper easyHelper;

    private EasyLogger easyLogger;

    private ModelService modelService;

    private SessionService sessionService;

    private int progressWeightage = 1;

    private Logger getLogger() {
        return logger;
    }

    @Override
    public void process(EasyExtensionTaskModel task) {
        validateParameterNotNull(task, "task can not be null");
        validateParameterNotNull(task.getType(), "task type can not be null");
        validateParameterNotNull(task.getLocalEvent(), "task event can not be null");
        validateParameterNotNull(task.getLocalEvent().getGlobalEvent(), "task global event can not be null");
        var extensionId = task.getLocalEvent().getGlobalEvent().getExtension();
        validateParameterNotNull(extensionId, "task extension can not be null");
        task.setStartTime(new Date());
        EasyEventStatusType status = EasyEventStatusType.RUNNING;
        task.setStatus(status);
        getModelService().save(task);
        getEasyLogger().logStart(task.getLocalEvent(), task.getType());
        try {
            sessionService.setAttribute("extensionId", extensionId);
            getModelService().refresh(task);
            this.processTask(task);
            status = EasyEventStatusType.SUCCESS;
        } catch (Exception exception) {
            getLogger().error("Unexpected error!", exception);
            getEasyLogger().logError(task.getLocalEvent(), task.getType(), exception);
            status = EasyEventStatusType.FAILED;
        } finally {
            sessionService.removeAttribute("extensionId");
            getEasyLogger().logEnd(task.getLocalEvent(), task.getType());
            getModelService().refresh(task);
            status = task.getStatus() == EasyEventStatusType.WARNING ? EasyEventStatusType.WARNING : status;
            task.setStatus(status);
            task.setEndTime(new Date());
            getModelService().save(task);
        }
    }

    protected EasyExtensionModel getExtension(EasyExtensionTaskModel task) {
        return task.getLocalEvent().getGlobalEvent().getExtension();
    }

    protected EasyRepositoryModel getRepository(EasyExtensionTaskModel task) {
        return task.getLocalEvent().getGlobalEvent().getRepository();
    }

    protected EasyEventTypeEnum getEventType(EasyExtensionTaskModel task) {
        return task.getLocalEvent().getGlobalEvent().getType();
    }

    protected String getExtensionDirectory(EasyExtensionTaskModel task){
        if(getEventType(task) == EasyEventTypeEnum.INSTALL_EXTENSION){
            return getEasyHelper().getAvailableVersionDirectory(getExtension(task));
        }else{
            return getEasyHelper().getInstallationDirectory(getExtension(task));
        }
    }

    protected String getGroovyResourcePath(EasyExtensionTaskModel task){
        return getExtension(task).getGroovyMainPath().replace("groovy", "resources");
    }

    /**
     * Performs an easy extension task.
     *
     * @param task the easy extension task
     */
    protected abstract void processTask(EasyExtensionTaskModel task);

    protected EasyHelper getEasyHelper() {
        return easyHelper;
    }

    /**
     * Sets easy core helper.
     *
     * @param easyHelper the easy core helper
     */
    public void setEasyHelper(EasyHelper easyHelper) {
        this.easyHelper = easyHelper;
    }

    protected EasyLogger getEasyLogger() {
        return easyLogger;
    }

    public void setEasyLogger(EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    protected int getProgressWeightage() {
        return progressWeightage;
    }

    public void setProgressWeightage(int progressWeightage) {
        this.progressWeightage = progressWeightage;
    }

    protected ModelService getModelService() {
        return modelService;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }
}
