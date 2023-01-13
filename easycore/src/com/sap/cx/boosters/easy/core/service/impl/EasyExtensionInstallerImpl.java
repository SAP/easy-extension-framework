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
import com.sap.cx.boosters.easy.core.tasks.common.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.dto.converter.Converter;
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

    private List<EasyExtensionTaskHook> easyExtensionInstallTaskHooks;

    private List<EasyExtensionTaskHook> easyExtensionUninstallTaskHooks;

    private List<EasyExtensionTask> easyExtensionInstallationTasks;

    private List<EasyExtensionTask> easyExtensionUninstallationTasks;

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    private EasyEventLogger easyEventLogger;

    private UserService userService;

    private KeyGenerator easyExtensionDeploymentIdGenerator;

    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Override
    public void loadEasyExtension(String repositoryCode, String extensionId, EasyExtensionActionParameters reloadParameters) {
        this.loadEasyExtension(getEasyExtension(repositoryCode, extensionId), reloadParameters);
    }

    @Override
    public void loadEasyExtension(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        LOG.info("Loading Easy Extension {}", easyExtension.getName());
        if (null != parameters.getUserId() && !userService.isAnonymousUser(userService.getUserForUID(parameters.getUserId()))) {
            userService.setCurrentUser(userService.getUserForUID(parameters.getUserId()));
        }
        String localEventId = easyExtensionDeploymentIdGenerator.generate().toString();
        final var start = Instant.now();
        logStart(parameters, easyExtension, "Deployment", localEventId );
        if(parameters.isInitImpexEnabled()){
            easyExtension.setInstalledVersion(null);
        }
        List<EasyExtensionTaskResult> deploymentResults = new ArrayList<>();
        deploymentResults.addAll(beforeInitExtension(easyExtension, parameters));
        deploymentResults.addAll(easyExtensionInstallationTasks.stream().map(task -> task.perform(easyExtension, parameters)).toList());
        deploymentResults.addAll(afterInitExtension(easyExtension, parameters));

        logEnd(parameters, easyExtension, deploymentResults, localEventId, start, "deployed");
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
        return extensionModelToEntityConverter.convert(easyExtensions.get(0));
    }

    private List<EasyExtensionTaskResult> beforeInitExtension(EasyExtension easyExtension, EasyExtensionActionParameters reloadParameters) {
        return easyExtensionInstallTaskHooks.stream().map(hook -> hook.before(easyExtension, reloadParameters)).toList();
    }

    private List<EasyExtensionTaskResult> afterInitExtension(EasyExtension easyExtension, EasyExtensionActionParameters reloadParameters) {
        return easyExtensionInstallTaskHooks.stream().map(hook -> hook.after(easyExtension, reloadParameters)).toList();
    }

    private List<EasyExtensionTaskResult> beforeUninstall(EasyExtension easyExtension,
                                                  EasyExtensionActionParameters reloadParameters) {
        return easyExtensionUninstallTaskHooks.stream().map(hook -> hook.before(easyExtension, reloadParameters)).toList();
    }

    private List<EasyExtensionTaskResult> afterUninstall(EasyExtension easyExtension,
                                                 EasyExtensionActionParameters reloadParameters) {
        return easyExtensionUninstallTaskHooks.stream().map(hook -> hook.after(easyExtension, reloadParameters)).toList();
    }

    @Override
    public void uninstallEasyExtension(final String repositoryCode, final String extensionId,
                                       final EasyExtensionActionParameters parameters) throws EasyCoreException {
        uninstallEasyExtension(getEasyExtension(repositoryCode, extensionId), parameters);
    }

    private void logStart(final EasyExtensionActionParameters parameters, final EasyExtension easyExtension,
                          final String type, final String localEventId) {
        if (null != parameters.getUserId() && !userService.isAnonymousUser(userService.getUserForUID(parameters.getUserId()))) {
            userService.setCurrentUser(userService.getUserForUID(parameters.getUserId()));
        }

        if (easyEventLogger.shouldLog()) {
            EventLogMessage logMessage = new EventLogMessage();
            logMessage.setGlobalEventId(parameters.getGlobalEventId());
            logMessage.setLocalEventId(localEventId);
            logMessage.setContextIdentifier(easyExtension.getId());
            logMessage.setMessage(type + " for easy extension started.");
            //easyEventLogger.logEvent(EasyEventLogContext.EXTENSION, EasyEventLogType.START, logMessage);
        }

    }

    private void logEnd(final EasyExtensionActionParameters parameters, final EasyExtension easyExtension,
                        final List<EasyExtensionTaskResult> taskResults, final String localEventId,
                        final Instant start, String type){
        if (easyEventLogger.shouldLog() && !taskResults.contains(EasyExtensionTaskResult.ERROR)) {
            EventLogMessage logMessage = new EventLogMessage();
            logMessage.setGlobalEventId(parameters.getGlobalEventId());
            logMessage.setLocalEventId(localEventId);
            logMessage.setContextIdentifier(easyExtension.getId());
            final Instant end = Instant.now();
            final Duration timeElapsed = Duration.between(start, end);
            logMessage.setMessage(String.format("Easy Extension %s %s in %s ms", easyExtension.getName(), type,
                    timeElapsed.toMillis()));
            //easyEventLogger.logEvent(EasyEventLogContext.EXTENSION, EasyEventLogType.UPDATE, logMessage);
        }
    }

    @Override
    public void uninstallEasyExtension(final EasyExtension easyExtension,
                                       final EasyExtensionActionParameters parameters) throws EasyCoreException {
        LOG.info("Uninstalling Easy Extension {}", easyExtension.getName());
        String localEventId = easyExtensionDeploymentIdGenerator.generate().toString();
        final var start = Instant.now();

        logStart(parameters, easyExtension, "Uninstallation", localEventId );

        List<EasyExtensionTaskResult> taskResults = new ArrayList<>();
        taskResults.addAll(beforeUninstall(easyExtension, parameters));
        taskResults.addAll(easyExtensionUninstallationTasks.stream().map(task -> task.perform(easyExtension,
                parameters)).toList());
        taskResults.addAll(afterUninstall(easyExtension, parameters));

        logEnd(parameters, easyExtension, taskResults, localEventId, start, "uninstalled");
    }

    /**
     * Sets install hooks.
     *
     * @param easyExtensionInstallTaskHooks the init hooks
     */
    public void setEasyExtensionInstallTaskHooks(List<EasyExtensionTaskHook> easyExtensionInstallTaskHooks) {
        this.easyExtensionInstallTaskHooks = easyExtensionInstallTaskHooks;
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

    public void setExtensionModelToEntityConverter(Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter) {
        this.extensionModelToEntityConverter = extensionModelToEntityConverter;
    }

    public void setEasyExtensionUninstallTaskHooks(List<EasyExtensionTaskHook> easyExtensionUninstallTaskHooks) {
        this.easyExtensionUninstallTaskHooks = easyExtensionUninstallTaskHooks;
    }

    public void setEasyExtensionUninstallationTasks(List<EasyExtensionTask> easyExtensionUninstallationTasks) {
        this.easyExtensionUninstallationTasks = easyExtensionUninstallationTasks;
    }
}
