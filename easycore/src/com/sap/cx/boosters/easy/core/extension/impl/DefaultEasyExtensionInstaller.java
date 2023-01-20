/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.logging.eventlogs.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.extension.task.hook.EasyExtensionTaskHook;
import com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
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

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateIfSingleResult;
import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNullStandardMessage;

/**
 * The default implementation class for {@link EasyExtensionInstaller} to perform the following operations for an
 * extension:
 * <ul>
 *     <li>installation</li>
 *     <li>re-installation</li>
 *     <li>uninstallation</li>
 * </ul>
 */
public class DefaultEasyExtensionInstaller implements EasyExtensionInstaller {
    /** The Logger constant for {@link DefaultEasyExtensionInstaller} */
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionInstaller.class);

    /** The instance for list of  {@link EasyExtensionTaskHook} for installation hooks. */
    private List<EasyExtensionTaskHook> easyExtensionInstallTaskHooks;

    /** The instance for list of  {@link EasyExtensionTaskHook} for uninstallation hooks. */
    private List<EasyExtensionTaskHook> easyExtensionUninstallTaskHooks;

    /** The instance for list of  {@link EasyExtensionTask} for tasks to perform for installation of an extension. */
    private List<EasyExtensionTask> easyExtensionInstallationTasks;

    /** The instance for list of  {@link EasyExtensionTask} for tasks to perform for uninstallation of an extension. */
    private List<EasyExtensionTask> easyExtensionUninstallationTasks;

    /** The instance of {@link GenericDao} for {@link EasyExtensionModel}. */
    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    /** The instance of {@link GenericDao} for {@link EasyRepositoryModel}. */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    /** The instance of {@link EasyEventLogger}. */
    private EasyEventLogger easyEventLogger;

    /** The instance of {@link UserService} */
    private UserService userService;

    /** The instance of {@link KeyGenerator} to generate local deployment id */
    private KeyGenerator easyExtensionDeploymentIdGenerator;

    /** The instance of {@link Converter} to convert {@link EasyExtensionModel} to {@link EasyExtension} */
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Override
    public void install(String repositoryCode, String extensionId, EasyExtensionActionParameters parameters) {
        validateParameterNotNullStandardMessage("repositoryCode", repositoryCode);
        validateParameterNotNullStandardMessage("extensionId", extensionId);
        validateParameterNotNullStandardMessage("parameters", parameters);
        this.install(getEasyExtension(repositoryCode, extensionId), parameters);
    }

    @Override
    public void install(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        validateParameterNotNullStandardMessage("easyExtension", easyExtension);
        validateParameterNotNullStandardMessage("parameters", parameters);
        LOG.info("Installing Easy Extension '{}'", easyExtension.getName());
        if (null != parameters.getUserId() && !userService.isAnonymousUser(userService.getUserForUID(parameters.getUserId()))) {
            userService.setCurrentUser(userService.getUserForUID(parameters.getUserId()));
        }
        if(parameters.isInitImpexEnabled()){
            easyExtension.setInstalledVersion(null);
        }
        List<EasyExtensionTaskResult> deploymentResults = new ArrayList<>();
        deploymentResults.addAll(beforeInstall(easyExtension, parameters));
        deploymentResults.addAll(easyExtensionInstallationTasks.stream().map(task -> task.perform(easyExtension, parameters)).toList());
        deploymentResults.addAll(afterInstall(easyExtension, parameters));
        LOG.info("Installed Easy Extension '{}' ...", easyExtension.getName());
    }

    /**
     * retrieves the easy extension from a repository with provided repository code for an easy extension id
     * @param repositoryCode the code of repository
     * @param extensionId the id of easy extension
     * @return the instance on {@link EasyExtension}
     */
    private EasyExtension getEasyExtension(String repositoryCode, String extensionId) {
        validateParameterNotNullStandardMessage("repositoryCode", repositoryCode);
        validateParameterNotNullStandardMessage("extensionId", extensionId);
        Map<String, Object> params = new HashMap<>();
        params.put(EasyRepositoryModel.CODE, repositoryCode);
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(params);
        validateIfSingleResult(repositories, String.format("Repository with code '%s' not found", repositoryCode), String.format("More than one(%s) repositories found with code '%s'", repositories.size(), repositoryCode));
        params = new HashMap<>();
        params.put(EasyExtensionModel.ID, extensionId);
        params.put(EasyExtensionModel.REPOSITORY, repositories.get(0));
        List<EasyExtensionModel> easyExtensions = easyExtensionGenericDao.find(params);
        validateIfSingleResult(repositories, String.format("Extension with id '%s' not found", extensionId), String.format("More than one(%s) extensions found with id '%s'", easyExtensions.size(), extensionId));
        return extensionModelToEntityConverter.convert(easyExtensions.get(0));
    }

    /**
     * executes the before methods of all injected installation hooks before installation/re-installation
     * @param easyExtension the easy extension
     * @param parameters the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> beforeInstall(EasyExtension easyExtension,
                                                  EasyExtensionActionParameters parameters) {
        return easyExtensionInstallTaskHooks.stream().map(hook -> hook.before(easyExtension, parameters)).toList();
    }

    /**
     * executes the after methods of all injected installation hooks after installation/re-installation
     * @param easyExtension the easy extension
     * @param parameters the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> afterInstall(EasyExtension easyExtension,
                                                 EasyExtensionActionParameters parameters) {
        return easyExtensionInstallTaskHooks.stream().map(hook -> hook.after(easyExtension, parameters)).toList();
    }

    /**
     * executes the before methods of all injected installation hooks before uninstallation
     * @param easyExtension the easy extension
     * @param parameters the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> beforeUninstall(EasyExtension easyExtension,
                                                  EasyExtensionActionParameters parameters) {
        return easyExtensionUninstallTaskHooks.stream().map(hook -> hook.before(easyExtension, parameters)).toList();
    }

    /**
     * executes the after methods of all injected installation hooks after installation
     * @param easyExtension the easy extension
     * @param parameters the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> afterUninstall(EasyExtension easyExtension,
                                                 EasyExtensionActionParameters parameters) {
        return easyExtensionUninstallTaskHooks.stream().map(hook -> hook.after(easyExtension, parameters)).toList();
    }

    @Override
    public void uninstall(final String repositoryCode, final String extensionId,
                          final EasyExtensionActionParameters parameters) throws EasyCoreException {
        validateParameterNotNullStandardMessage("repositoryCode", repositoryCode);
        validateParameterNotNullStandardMessage("extensionId", extensionId);
        validateParameterNotNullStandardMessage("parameters", parameters);
        uninstall(getEasyExtension(repositoryCode, extensionId), parameters);
    }



    @Override
    public void uninstall(final EasyExtension easyExtension,
                          final EasyExtensionActionParameters parameters) throws EasyCoreException {
        validateParameterNotNullStandardMessage("easyExtension", easyExtension);
        validateParameterNotNullStandardMessage("parameters", parameters);
        LOG.info("Uninstalling Easy Extension {}", easyExtension.getName());
        String localEventId = easyExtensionDeploymentIdGenerator.generate().toString();
        final var start = Instant.now();

        List<EasyExtensionTaskResult> taskResults = new ArrayList<>();
        taskResults.addAll(beforeUninstall(easyExtension, parameters));
        taskResults.addAll(easyExtensionUninstallationTasks.stream().map(task -> task.perform(easyExtension,
                parameters)).toList());
        taskResults.addAll(afterUninstall(easyExtension, parameters));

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

    /**
     * Sets easy extension deployment id generator.
     *
     * @param easyExtensionDeploymentIdGenerator the easy extension deployment id generator
     */
    public void setEasyExtensionDeploymentIdGenerator(KeyGenerator easyExtensionDeploymentIdGenerator) {
        this.easyExtensionDeploymentIdGenerator = easyExtensionDeploymentIdGenerator;
    }

    /**
     * Sets user service.
     *
     * @param userService the user service
     */
    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    /**
     * Sets extension model to entity converter.
     *
     * @param extensionModelToEntityConverter the extension model to entity converter
     */
    public void setExtensionModelToEntityConverter(Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter) {
        this.extensionModelToEntityConverter = extensionModelToEntityConverter;
    }

    /**
     * Sets easy extension uninstall task hooks.
     *
     * @param easyExtensionUninstallTaskHooks the easy extension uninstall task hooks
     */
    public void setEasyExtensionUninstallTaskHooks(List<EasyExtensionTaskHook> easyExtensionUninstallTaskHooks) {
        this.easyExtensionUninstallTaskHooks = easyExtensionUninstallTaskHooks;
    }

    /**
     * Sets easy extension uninstallation tasks.
     *
     * @param easyExtensionUninstallationTasks the easy extension uninstallation tasks
     */
    public void setEasyExtensionUninstallationTasks(List<EasyExtensionTask> easyExtensionUninstallationTasks) {
        this.easyExtensionUninstallationTasks = easyExtensionUninstallationTasks;
    }
}
