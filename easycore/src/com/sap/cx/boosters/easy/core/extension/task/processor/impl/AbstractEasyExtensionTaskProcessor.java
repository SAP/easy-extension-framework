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

import java.io.File;
import java.nio.file.Path;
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
    public void process(final EasyExtensionTaskModel task) {
        validateParameterNotNull(task, "task can not be null");
        validateParameterNotNull(task.getType(), "task type can not be null");
        validateParameterNotNull(task.getLocalEvent(), "task event can not be null");
        validateParameterNotNull(task.getLocalEvent().getGlobalEvent(), "task global event can not be null");
        final var extensionId = task.getLocalEvent().getGlobalEvent().getExtension();
        validateParameterNotNull(extensionId, "task extension can not be null");
        // Refresh before reading status so we see any FAILED result written by a prior processor for this task.
        getModelService().refresh(task);
        if (task.getStatus() == EasyEventStatusType.FAILED) {
            getLogger().warn("Skipping processor '{}' for task type '{}' — task already in FAILED state.",
                    getClass().getSimpleName(), task.getType());
            return;
        }
        task.setStartTime(new Date());
        EasyEventStatusType status = EasyEventStatusType.RUNNING;
        task.setStatus(status);
        getModelService().save(task);
        getEasyLogger().logStart(task.getLocalEvent(), task.getType());
        try {
            sessionService.setAttribute("extensionId", extensionId.getId());
            getModelService().refresh(task);
            this.processTask(task);
            status = EasyEventStatusType.SUCCESS;
        } catch (final Exception exception) {
            getLogger().error("Unexpected error!", exception);
            getEasyLogger().logError(task.getLocalEvent(), task.getType(), exception);
            status = EasyEventStatusType.FAILED;
        } finally {
            sessionService.removeAttribute("extensionId");
            getEasyLogger().logEnd(task.getLocalEvent(), task.getType());
            getModelService().refresh(task);
            // A concurrent processor (or the task itself via logError) may have written WARNING or FAILED
            // to the DB. Let the DB value win for those terminal states; only promote RUNNING → SUCCESS/FAILED
            // using the local outcome when the DB still shows RUNNING.
            final EasyEventStatusType dbStatus = task.getStatus();
            if (dbStatus != EasyEventStatusType.WARNING && dbStatus != EasyEventStatusType.FAILED) {
                task.setStatus(status);
            }
            task.setEndTime(new Date());
            getModelService().save(task);
        }
    }

    protected EasyExtensionModel getExtension(final EasyExtensionTaskModel task) {
        return task.getLocalEvent().getGlobalEvent().getExtension();
    }

    protected EasyRepositoryModel getRepository(final EasyExtensionTaskModel task) {
        return task.getLocalEvent().getGlobalEvent().getRepository();
    }

    protected EasyEventTypeEnum getEventType(final EasyExtensionTaskModel task) {
        return task.getLocalEvent().getGlobalEvent().getType();
    }

    protected String getExtensionDirectory(final EasyExtensionTaskModel task) {
        final boolean startup = Boolean.TRUE.equals(task.getLocalEvent().getGlobalEvent().getStartup());
        final EasyEventTypeEnum eventType = getEventType(task);
        if (eventType == EasyEventTypeEnum.REINSTALL_EXTENSION && startup) {
            // Startup reinstall: files already on disk in the live (installed) slot
            return getEasyHelper().getInstallationDirectory(getExtension(task));
        } else if (eventType == EasyEventTypeEnum.REINSTALL_EXTENSION || eventType == EasyEventTypeEnum.INSTALL_EXTENSION) {
            // Non-startup install/reinstall: new content is in the inactive (available) slot
            final EasyExtensionModel extension = getExtension(task);
            final String availableDir = getEasyHelper().getAvailableVersionDirectory(task.getLocalEvent().getGlobalEvent());
            // Surface the stale-slot warning (SLF4J-only in DefaultEasyCoreHelper) to the event log
            // so operators watching the event UI can see that a prior install may have failed mid-way.
            if (extension.getCurrentPhase() == null && new File(availableDir).exists()) {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(),
                        String.format("WARNING: extension '%s' has null currentPhase but target slot '%s' already exists — possible incomplete prior install. Proceeding with overwrite.",
                                extension.getId(), availableDir));
            }
            return availableDir;
        } else {
            return getEasyHelper().getInstallationDirectory(task.getLocalEvent().getGlobalEvent());
        }
    }

    protected String getGroovyResourcePath(final EasyExtensionTaskModel task) {
        return getResourcePath(getExtension(task));
    }

    /**
     * @param extension the extension
     * @return the path of its resources, relative to its directory, or null if it has no Groovy source path
     */
    public static String getResourcePath(final EasyExtensionModel extension) {
        final String groovyMainPath = extension.getGroovyMainPath();
        if (groovyMainPath == null) {
            return null;
        }
        // Replace only the "groovy" source-set directory segment with "resources",
        // not every occurrence of "groovy" in the full path.
        final Path groovyPath = Path.of(groovyMainPath);
        final Path parent = groovyPath.getParent();
        // parent = "src/main"; resolve("resources") appends as child → "src/main/resources"
        // resolveSibling would replace "main" with "resources" → "src/resources" (wrong)
        return parent == null ? "resources" : parent.resolve("resources").toString();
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
    public void setEasyHelper(final EasyHelper easyHelper) {
        this.easyHelper = easyHelper;
    }

    protected EasyLogger getEasyLogger() {
        return easyLogger;
    }

    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    protected int getProgressWeightage() {
        return progressWeightage;
    }

    public void setProgressWeightage(final int progressWeightage) {
        this.progressWeightage = progressWeightage;
    }

    protected ModelService getModelService() {
        return modelService;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setSessionService(final SessionService sessionService) {
        this.sessionService = sessionService;
    }
}
