/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.eventlogs.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionTaskHook;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The type Easy extension installer.
 */
public class EasyExtensionInstallerImpl implements EasyExtensionInstaller {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInstallerImpl.class);

    private List<EasyExtensionTaskHook> easyExtensionTaskHooks;

    private List<EasyExtensionTask> easyExtensionInstallationTasks;

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    private EasyEventLogger easyEventLogger;

    private UserService userService;

    private KeyGenerator easyExtensionDeploymentIdGenerator;

    @Override
    public void loadEasyExtension(String repositoryCode, String extensionId, EasyExtensionReloadParameters reloadParameters) {
        this.loadEasyExtension(getEasyExtension(repositoryCode, extensionId), reloadParameters);
    }

    @Override
    public void loadEasyExtension(EasyExtension easyExtension, EasyExtensionReloadParameters reloadParameters) {
        LOG.info("Loading Easy Extension {}", easyExtension.getName());
        if (null != reloadParameters.getUserId() && !userService.isAnonymousUser(userService.getUserForUID(reloadParameters.getUserId()))) {
            userService.setCurrentUser(userService.getUserForUID(reloadParameters.getUserId()));
        }
        String localEventId = easyExtensionDeploymentIdGenerator.generate().toString();
        if (easyEventLogger.shouldLog()) {
            EventLogMessage logMessage = new EventLogMessage();
            logMessage.setGlobalEventId(reloadParameters.getGlobalEventId());
            logMessage.setLocalEventId(localEventId);
            logMessage.setContextIdentifier(easyExtension.getId());
            logMessage.setMessage("Deployment for easy extension started.");
            easyEventLogger.logEvent(EasyEventLogContext.EXTENSION, EasyEventLogType.START, logMessage);
        }
        final var start = Instant.now();
        List<EasyExtensionTaskResult> taskResults = new ArrayList<>();
        taskResults.addAll(beforeInitExtension(easyExtension, reloadParameters));
        taskResults.addAll(easyExtensionInstallationTasks.stream().map(task -> task.perform(easyExtension, reloadParameters)).toList());
        taskResults.addAll(afterInitExtension(easyExtension, reloadParameters));

        if (easyEventLogger.shouldLog() && !taskResults.contains(EasyExtensionTaskResult.ERROR)) {
            EventLogMessage logMessage = new EventLogMessage();
            logMessage.setGlobalEventId(reloadParameters.getGlobalEventId());
            logMessage.setLocalEventId(localEventId);
            logMessage.setContextIdentifier(easyExtension.getId());
            final Instant end = Instant.now();
            final Duration timeElapsed = Duration.between(start, end);
            logMessage.setMessage(String.format("Easy Extension %s loaded in %s ms", easyExtension.getName(),
                    timeElapsed.toMillis()));
            easyEventLogger.logEvent(EasyEventLogContext.EXTENSION, EasyEventLogType.UPDATE, logMessage);
        }
    }

    private EasyExtension getEasyExtension(String repositoryCode, String extensionId) {
        ServicesUtil.validateParameterNotNullStandardMessage("repositoryCode", repositoryCode);
        ServicesUtil.validateParameterNotNullStandardMessage("extensionId", extensionId);
        Map<String, Object> params = new HashMap<>();
        params.put(EasyRepositoryModel.CODE, repositoryCode);
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(params);
        ServicesUtil.validateIfSingleResult(repositories, String.format("Repository with code '%s' not found", repositoryCode), String.format("More than one(%s) repositories found with code '%s'", repositories.size(), repositoryCode));
        params = new HashMap<>();
        params.put(EasyExtensionModel.ID, extensionId);
        params.put(EasyExtensionModel.REPOSITORY, repositories.get(0));
        List<EasyExtensionModel> easyExtensions = easyExtensionGenericDao.find(params);
        ServicesUtil.validateIfSingleResult(repositories, String.format("Extension with id '%s' not found", extensionId), String.format("More than one(%s) extensions found with id '%s'", easyExtensions.size(), extensionId));
        return convert(easyExtensions.get(0));
    }

    private EasyExtension convert(EasyExtensionModel model) {
        return EasyExtension.instance().withId(model.getId()).withName(model.getName()).withDescription(model.getDescription()).withInit(model.getInit()).withPath(model.getPath()).withGroovyMainPath(model.getGroovyMainPath()).withGroovyTestPath(model.getGroovyTestPath()).withIcon(model.getIcon()).withVersion(model.getVersion());
    }

    private List<EasyExtensionTaskResult> beforeInitExtension(EasyExtension easyExtension, EasyExtensionReloadParameters reloadParameters) {
        return easyExtensionTaskHooks.stream().map(hook -> hook.beforeInit(easyExtension, reloadParameters)).toList();
    }

    private List<EasyExtensionTaskResult> afterInitExtension(EasyExtension easyExtension, EasyExtensionReloadParameters reloadParameters) {
        return easyExtensionTaskHooks.stream().map(hook -> hook.afterInit(easyExtension, reloadParameters)).toList();
    }

    @Override
    public void uninstallEasyExtension(String repositoryCode, String extensionId) throws EasyCoreException {
        throw new UnsupportedOperationException("Feature not supported yet");
    }

    @Override
    public void uninstallEasyExtension(EasyExtension easyExtension) throws EasyCoreException {
        throw new UnsupportedOperationException("Feature not supported yet");
    }

    /**
     * Sets init hooks.
     *
     * @param easyExtensionTaskHooks the init hooks
     */
    public void setEasyExtensionTaskHooks(List<EasyExtensionTaskHook> easyExtensionTaskHooks) {
        this.easyExtensionTaskHooks = easyExtensionTaskHooks;
    }

    /**
     * Sets easy extension installation tasks.
     *
     * @param easyExtensionInstallationTasks the easy extension installation tasks
     */
    public void setEasyExtensionInstallationTasks(List<EasyExtensionTask> easyExtensionInstallationTasks) {
        this.easyExtensionInstallationTasks = easyExtensionInstallationTasks;
    }

    /**
     * Sets easy extension generic dao.
     *
     * @param easyExtensionGenericDao the easy extension generic dao
     */
    public void setEasyExtensionGenericDao(GenericDao<EasyExtensionModel> easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    /**
     * Sets easy event logger.
     *
     * @param easyEventLogger the easy event logger
     */
    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }

    public void setEasyExtensionDeploymentIdGenerator(KeyGenerator easyExtensionDeploymentIdGenerator) {
        this.easyExtensionDeploymentIdGenerator = easyExtensionDeploymentIdGenerator;
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }
}
