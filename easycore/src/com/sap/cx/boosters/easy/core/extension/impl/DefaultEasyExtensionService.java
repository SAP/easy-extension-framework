/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask;
import com.sap.cx.boosters.easy.core.extension.task.hook.EasyExtensionTaskHook;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.dao.SortParameters;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNullStandardMessage;

/**
 * The default implementation class for {@link EasyExtensionService} to perform the following operations for an
 * extension:
 * <ul>
 *     <li>installation/re-installation of multiple extensions</li>
 *     <li>installation/re-installation of single extension</li>
 *     <li>uninstallation of single extension</li>
 * </ul>
 */
public class DefaultEasyExtensionService implements EasyExtensionService {

    /**
     * The logger constant for {@link DefaultEasyExtensionService}
     */
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);
    private static final String REPO_CODE = "repoCode";
    private static final String EXTENSION_ID = "extensionId";
    private static final String PARAMETERS = "parameters";
    private static final String EXTENSION = "extension";

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    /**
     * The instance of {@link EasyCoreHelper}
     */
    private EasyCoreHelper easyCoreHelper;

    /**
     * The instance of {@link GenericDao} for {@link EasyExtensionModel}
     */
    private EasyExtensionDao easyExtensionGenericDao;

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    /**
     * The instance of {@link Converter} for converting {@link EasyExtensionModel} to {@link EasyExtension}
     */
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    /**
     * The instance for list of  {@link EasyExtensionTaskHook} for installation hooks.
     */
    private List<EasyExtensionTaskHook> easyExtensionInstallTaskHooks;

    /**
     * The instance for list of  {@link EasyExtensionTaskHook} for uninstallation hooks.
     */
    private List<EasyExtensionTaskHook> easyExtensionUninstallTaskHooks;

    /**
     * The instance for list of  {@link EasyExtensionTask} for tasks to perform for installation of an extension.
     */
    private List<EasyExtensionTask> easyExtensionInstallationTasks;

    /**
     * The instance for list of  {@link EasyExtensionTask} for tasks to perform for uninstallation of an extension.
     */
    private List<EasyExtensionTask> easyExtensionUninstallationTasks;

    /**
     * The instance of {@link UserService}
     */
    private UserService userService;

    @Override
    public synchronized void installExtensions(List<EasyExtension> extensions,
                                               final EasyExtensionActionParameters parameters) {
        validateParameterNotNullStandardMessage(EasyRepositoryModel.EXTENSIONS, extensions);
        validateParameterNotNullStandardMessage(PARAMETERS, parameters);
        if (easyCoreHelper.easyEnabled()) {
            LOG.info("Submitting background installation for easy extensions...");
            for (var extension : extensions) {
                try {
                    this.validateInstallation(extension, false, false, true);
                    this.installExtension(extension, parameters);
                } catch (Exception exception) {
                    LOG.error("Re-installation of Easy extension '{}' from repository '{}' failed on server startup.", extension.getId(), extension.getRepoCode(), exception);
                }
            }

        } else {
            throwEasyDisabledException();
        }
    }

    @Override
    public void validateInstallation(EasyExtension extension, boolean validatePrerequisites, boolean validateRepoVersion, boolean validateInstalledVersion) throws EasyCoreException {
        if (validatePrerequisites) {
            validateRequiredEasyExtensions(extension);
            validateRequiredCommerceExtensions(extension);
        }
        this.validateExtensionHash(extension, validateRepoVersion, validateInstalledVersion);
    }

    @Override
    public void validateUnInstallation(EasyExtension extension) throws EasyCoreException {
        validateDependents(extension);
        this.validateExtensionHash(extension, false, true);
    }

    private void validateDependents(EasyExtension extension) throws EasyCoreException {
        if (this.getInstalledExtensions().stream().map(EasyExtension::getRequires).filter(MapUtils::isNotEmpty)
                .filter(requires -> requires.containsKey("easy")).map(requires -> requires.get("easy"))
                .anyMatch(dependencies -> dependencies.contains(String.format("%s:%s", extension.getGroupId(), extension.getId())))) {
            throw new EasyCoreException("This extension has dependent installed extensions, can't uninstall it. Please uninstall dependent extensions before installing it.");
        }
    }

    private static void validateRequiredCommerceExtensions(EasyExtension extension) throws EasyCoreException {
        if (MapUtils.isNotEmpty(extension.getRequires()) && extension.getRequires().containsKey(EasyCoreConstants.COMMERCE)) {
            List<String> deployedCommerceExtensions = Registry.getCurrentTenant().getTenantSpecificExtensionNames();
            for (String extName : extension.getRequires().get(EasyCoreConstants.COMMERCE)) {
                if (!deployedCommerceExtensions.contains(extName)) {
                    throw new EasyCoreException("Require Commerce extension '" + extName + "'. Please deploy first.");
                }
            }
        }
    }

    private void validateRequiredEasyExtensions(EasyExtension extension) throws EasyCoreException {
        if (MapUtils.isNotEmpty(extension.getRequires()) && extension.getRequires().containsKey(EasyCoreConstants.EASY.toLowerCase())) {
            for (String requiredExtension : extension.getRequires().get(EasyCoreConstants.EASY)) {
                Map<String, Object> params = getParameters(requiredExtension);
                List<EasyExtensionModel> models = this.easyExtensionGenericDao.find(params);
                if (CollectionUtils.isEmpty(models)) {
                    throw new EasyCoreException("Require Easy extension '" + params.get(EasyExtensionModel.GROUPID) + ":" + params.get(EasyExtensionModel.ID) + "'. Please install first.");
                }
            }
        }
    }

    private Map<String, Object> getParameters(String requiredExtension) {
        Map<String, Object> params = new HashMap<>();
        if (requiredExtension.contains(":")) {
            String[] requiredExtensionAttributes = requiredExtension.split(":");
            params.put(EasyExtensionModel.GROUPID, requiredExtensionAttributes[0]);
            params.put(EasyExtensionModel.ID, requiredExtensionAttributes[1]);
            params.put(EasyExtensionModel.INSTALLED, true);
        } else {
            params.put(EasyExtensionModel.ID, requiredExtension);
        }
        return params;
    }

    @Override
    public void validateInstallation(String repoCode, String id, boolean validatePrerequisites, boolean validateRepoVersion, boolean validateInstalledVersion) throws EasyCoreException {
        this.validateInstallation(this.getExtensionByRepositoryCodeAndExtensionId(repoCode, id), validatePrerequisites, validateRepoVersion, validateInstalledVersion);
    }

    @Override
    public void validateUnInstallation(String repoCode, String id) throws EasyCoreException {
        this.validateUnInstallation(this.getExtensionByRepositoryCodeAndExtensionId(repoCode, id));
    }

    private static void throwEasyDisabledException() {
        throw new UnsupportedOperationException("Easy is disabled.");
    }

    @Override
    public void installExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters) throws EasyCoreException {
        validateParameterNotNullStandardMessage(REPO_CODE, repoCode);
        validateParameterNotNullStandardMessage(EXTENSION_ID, extensionId);
        validateParameterNotNullStandardMessage(PARAMETERS, parameters);
        this.installExtension(this.getExtensionByRepositoryCodeAndExtensionId(repoCode, extensionId), parameters);
    }

    @Override
    public void installExtension(EasyExtension extension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        validateParameterNotNullStandardMessage(EXTENSION, extension);
        validateParameterNotNullStandardMessage(PARAMETERS, parameters);
        if (easyCoreHelper.easyEnabled()) {
            if (!easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(extension)) {
                throw new EasyCoreException("This extension is not supported on the deployed easy version.");
            }
            LOG.info("Installing Easy Extension '{}' from repository '{}'", extension.getName(),
                    extension.getRepoCode());
            if (null != parameters.getUserId() && !userService.isAnonymousUser(userService.getUserForUID(parameters.getUserId()))) {
                userService.setCurrentUser(userService.getUserForUID(parameters.getUserId()));
            }

            List<EasyExtensionTaskResult> deploymentResults = new ArrayList<>(beforeInstall(extension, parameters));

            for (EasyExtensionTask task : easyExtensionInstallationTasks) {
                deploymentResults.add(task.perform(extension, parameters));
            }
            deploymentResults.addAll(afterInstall(extension, parameters));
            if (deploymentResults.contains(EasyExtensionTaskResult.ERROR)) {
                throw new EasyCoreException("Extension installation could not perform all tasks successfully. Refer to the task specific logs for errors.");
            }
            LOG.info("Installed Easy Extension '{}' from repository '{}' ...", extension.getName(), extension.getRepoCode());
        } else {
            throwEasyDisabledException();
        }
    }

    @Override
    public void uninstallExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters) throws EasyCoreException {
        validateParameterNotNullStandardMessage(REPO_CODE, repoCode);
        validateParameterNotNullStandardMessage(EXTENSION_ID, extensionId);
        validateParameterNotNullStandardMessage(PARAMETERS, parameters);
        this.uninstallExtension(this.getExtensionByRepositoryCodeAndExtensionId(repoCode, extensionId), parameters);
    }

    @Override
    public void uninstallExtension(EasyExtension extension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        if (easyCoreHelper.easyEnabled()) {
            validateParameterNotNullStandardMessage(EXTENSION, extension);
            validateParameterNotNullStandardMessage(PARAMETERS, parameters);
            LOG.info("Uninstalling Easy Extension '{}' from repository '{}'", extension.getName(), extension.getRepoCode());
            this.validateUnInstallation(extension);
            List<EasyExtensionTaskResult> taskResults = new ArrayList<>(beforeUninstall(extension, parameters));

            for (EasyExtensionTask task : easyExtensionUninstallationTasks) {
                taskResults.add(task.perform(extension, parameters));
            }
            taskResults.addAll(afterUninstall(extension, parameters));
            if (taskResults.contains(EasyExtensionTaskResult.ERROR)) {
                throw new EasyCoreException("Extension uninstallation could not perform all tasks successfully. Refer to the task specific logs for errors.");
            }
            LOG.info("Uninstalled Easy Extension '{}' from repository '{}'", extension.getName(), extension.getRepoCode());
        } else {
            throwEasyDisabledException();
        }
    }

    @Override
    public EasyExtension getExtensionByRepositoryCodeAndExtensionId(String repoCode, String extensionId) {
        return extensionModelToEntityConverter.convert(getExtensionForRepositoryCodeAndExtensionId(repoCode, extensionId));
    }

    @Override
    public EasyExtensionModel getExtensionForRepositoryCodeAndExtensionId(String repoCode, String extensionId) {
        validateParameterNotNullStandardMessage(REPO_CODE, repoCode);
        validateParameterNotNullStandardMessage(EXTENSION_ID, extensionId);
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, repoCode));
        ServicesUtil.validateIfSingleResult(repositories, String.format("No repository found with code '%s'",
                repoCode), String.format("Multiple repositories found with code '%s'", repoCode));
        Map<String, Object> parameters = new HashMap<>();
        parameters.put(EasyExtensionModel.REPOSITORY, repositories.get(0));
        parameters.put(EasyExtensionModel.ID, extensionId);
        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(parameters);
        ServicesUtil.validateIfSingleResult(extensions, String.format("No easy extension found with id '%s' in " +
                "repository '%s'", extensionId, repoCode), String.format("Multiple extensions found with code" +
                "'%s' in repository '%s'", extensionId, repoCode));

        return extensions.get(0);
    }

    @Override
    public List<EasyExtension> getInstalledExtensions() {
        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(Map.of(EasyExtensionModel.INSTALLED,
                Boolean.TRUE), SortParameters.singletonAscending(EasyExtensionModel.PRIORITY));
        return CollectionUtils.isEmpty(extensions) ? Collections.emptyList() : Converters.convertAll(extensions, extensionModelToEntityConverter);
    }

    private void validateExtensionHash(EasyExtension extension, boolean validateRepoVersion, boolean validateInstalledVersion) throws EasyCoreException {
        try {
            if (easyCoreHelper.isEasyExtensionCheckHashEnabled()) {
                validateHashForRepositoryVersion(extension, validateRepoVersion);

                validateHashForInstalledVersion(extension, validateInstalledVersion);
            }
        } catch (IOException | NoSuchAlgorithmException exception) {
            throw new EasyCoreException("Could not calculate hash for easy extension", exception);
        }
    }

    private void validateHashForInstalledVersion(EasyExtension extension, boolean validateInstalledVersion) throws EasyCoreException, IOException, NoSuchAlgorithmException {
        if (validateInstalledVersion) {
            String extensionDirectoryPath = easyCoreHelper.getInstallationDirectory(extension);
            if (!Path.of(extensionDirectoryPath).toFile().exists()) {
                throw new EasyCoreException("Easy extension '" + extension.getId() + "' is not found. Cannot proceed with action!");
            }
            String calculatedInstalledVersionHash = easyCoreHelper.getHashForDirectory(extensionDirectoryPath);
            Map<ExtensionVersionType, String> hash = getExtensionForRepositoryCodeAndExtensionId(extension.getRepoCode(), extension.getId()).getHash();
            String storedInstalledVersionHash = hash == null ? null : hash.get(ExtensionVersionType.INSTALLED);
            if (!Objects.equals(storedInstalledVersionHash, calculatedInstalledVersionHash)) {
                throw new EasyCoreException("Invalidate extension state. It seems unauthorised modification has been done to the extension files at file system.");
            }
        }
    }

    private void validateHashForRepositoryVersion(EasyExtension extension, boolean validateRepoVersion) throws EasyCoreException, IOException, NoSuchAlgorithmException {
        if (validateRepoVersion) {
            String extensionDirectoryPath = easyCoreHelper.getRepositoryDirectory(extension);
            if (!Path.of(extensionDirectoryPath).toFile().exists()) {
                throw new EasyCoreException("Easy extension '" + extension.getId() + "' is not found. Please update repository.");
            }
            String calculatedRepositoryVersionHash = easyCoreHelper.getHashForDirectory(extensionDirectoryPath);
            Map<ExtensionVersionType, String> hash = getExtensionForRepositoryCodeAndExtensionId(extension.getRepoCode(), extension.getId()).getHash();

            String storedRepositoryVersionHash = hash == null ? null : hash.get(ExtensionVersionType.AVAILABLE);
            if (!Objects.equals(storedRepositoryVersionHash, calculatedRepositoryVersionHash)) {
                throw new EasyCoreException("Invalidate extension state. It seems unauthorised modification has been done to the extension files at file system.");
            }
        }
    }

    /**
     * executes the before methods of all injected installation hooks before installation/re-installation
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> beforeInstall(EasyExtension easyExtension,
                                                        EasyExtensionActionParameters parameters) {
        return easyExtensionInstallTaskHooks.stream().map(hook -> hook.before(easyExtension, parameters)).toList();
    }

    /**
     * executes the after methods of all injected installation hooks after installation/re-installation
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> afterInstall(EasyExtension easyExtension,
                                                       EasyExtensionActionParameters parameters) {
        return easyExtensionInstallTaskHooks.stream().map(hook -> hook.after(easyExtension, parameters)).toList();
    }

    /**
     * executes the before methods of all injected installation hooks before uninstallation
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> beforeUninstall(EasyExtension easyExtension,
                                                          EasyExtensionActionParameters parameters) {
        return easyExtensionUninstallTaskHooks.stream().map(hook -> hook.before(easyExtension, parameters)).toList();
    }

    /**
     * executes the after methods of all injected installation hooks after installation
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters containing the details of the task to be performed
     * @return the results of hooks executions
     */
    private List<EasyExtensionTaskResult> afterUninstall(EasyExtension easyExtension,
                                                         EasyExtensionActionParameters parameters) {
        return easyExtensionUninstallTaskHooks.stream().map(hook -> hook.after(easyExtension, parameters)).toList();
    }

    /**
     * Gets configuration service.
     *
     * @return the configurationService
     */
    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configurationService to set
     */
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets easy extension dao.
     *
     * @param easyExtensionGenericDao the easy extension generic dao
     */
    public void setEasyExtensionGenericDao(EasyExtensionDao easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    /**
     * Gets easy extension dao.
     *
     * @return the easy extension generic dao
     */
    public EasyExtensionDao getEasyExtensionGenericDao() {
        return easyExtensionGenericDao;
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
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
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
     * Sets user service.
     *
     * @param userService the user service
     */
    public void setUserService(UserService userService) {
        this.userService = userService;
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
