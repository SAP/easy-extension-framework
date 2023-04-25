/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.CLOUD_AZURE_BLOB_STORAGE_STRATEGY;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY;

/**
 * The default implementation class for {@link EasyInstaller} to perform the following operations:
 * <ul>
 *     <li>Update repository from remote location</li>
 *     <li>installation/re-installation</li>
 *     <li>uninstallation</li>
 * </ul>
 */
public class DefaultEasyInstaller implements EasyInstaller {


    /**
     * The logger for {@link DefaultEasyInstaller}
     */
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyInstaller.class);

    /**
     * The instance of {@link EasyExtensionService}
     */
    private EasyExtensionService easyExtensionService;

    /**
     * The instance of {@link EasyRepositoryService}
     */
    private EasyRepositoryService easyRepositoryService;

    /**
     * The instance of {@link EventService}
     */
    private EventService eventService;

    /**
     * The instance of {@link ClusterService}
     */
    private ClusterService clusterService;

    /**
     * The instance of {@link UserService}
     */
    private UserService userService;

    /**
     * The instance of {@link KeyGenerator}
     */
    private KeyGenerator easyExtensionDeploymentIdGenerator;

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private boolean startupReinstallRunning = false;

    @Override
    public void updateRepository(String code) throws EasyCoreException {
        LOG.info("Updating repository [{}] from remote...", code);
        easyRepositoryService.updateRepository(code, true);
        LOG.info("Updated repository [{}] from remote successfully.", code);
        if (clusterService.isClusteringEnabled()) {
            LOG.info("Dispatching update repository request to other cluster nodes...");
            EasyExtensionEvent event = new EasyExtensionEvent();
            event.setClusterId(clusterService.getClusterId());
            event.setEventType(EasyEventType.UPDATE_REPOSITORY);
            event.setRepoCode(code);
            eventService.publishEvent(event);
            LOG.info("Dispatched update repository event to other cluster nodes.");
        }
    }

    @Override
    public void updateRepositoryOnCurrentNode(String code) throws EasyCoreException {
        LOG.info("Updating repository [{}] from remote...", code);
        easyRepositoryService.updateRepository(code, false);
        LOG.info("Updated repository [{}] from remote successfully.", code);
    }

    @Override
    public void install(String repositoryCode, String extensionId) throws EasyCoreException {
        LOG.info("Installing easy extension. Repository code '{}', Extension id: '{}'", repositoryCode, extensionId);
        String user = userService.getCurrentUser().getUid();
        String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
        EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                .withInitImpexEnabled(true).withInitScriptEnabled(true).withInitPropertiesEnabled(true)
                .withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(user);
        this.install(repositoryCode, extensionId, parameters);
        LOG.info("Installed easy extension. Repository code '{}', Extension id: '{}'", repositoryCode, extensionId);
        dispatchExtensionEvent(repositoryCode, extensionId, parameters, EasyEventType.INSTALL_EXTENSION);
    }

    @Override
    public void reinstall(String repositoryCode, String extensionId) throws EasyCoreException {
        LOG.info("Installing easy extension. Repository code '{}', Extension id: '{}'", repositoryCode, extensionId);
        String user = userService.getCurrentUser().getUid();
        String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
        EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                .withInitImpexEnabled(false).withInitScriptEnabled(true).withInitPropertiesEnabled(true)
                .withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(user).withReinstall(true);
        easyExtensionService.validateInstallation(repositoryCode, extensionId, false, false, true);
        easyExtensionService.installExtension(repositoryCode, extensionId, parameters);
        LOG.info("Installed easy extension. Repository code '{}', Extension id: '{}'", repositoryCode, extensionId);
        dispatchExtensionEvent(repositoryCode, extensionId, parameters, EasyEventType.INSTALL_EXTENSION);
    }

    @Override
    public void uninstall(String repositoryCode, String extensionId) throws EasyCoreException {
        LOG.info("Uninstalling easy extension. Repository code '{}', Extension id: '{}'", repositoryCode, extensionId);
        String user = userService.getCurrentUser().getUid();
        String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
        EasyExtensionActionParameters parameters =
                EasyExtensionActionParameters.instance().withUninstall(true).withGlobalEventId(globalDeploymentId).withUserId(user);
        this.uninstall(repositoryCode, extensionId, parameters);
        LOG.info("Uninstalled easy extension. Repository code '{}', Extension id: '{}'", repositoryCode, extensionId);
        dispatchExtensionEvent(repositoryCode, extensionId, parameters, EasyEventType.UNINSTALL_EXTENSION);
    }

    private void dispatchExtensionEvent(String repositoryCode, String extensionId,
                                        EasyExtensionActionParameters parameters, EasyEventType eventType) {
        if (clusterService.isClusteringEnabled()) {
            LOG.info("Dispatching installation event to other cluster nodes...");
            EasyExtensionEvent event = new EasyExtensionEvent();
            event.setClusterId(clusterService.getClusterId());
            event.setEventType(eventType);
            event.setRepoCode(repositoryCode);
            event.setExtensionId(extensionId);
            event.setEventOwner(parameters.getUserId());
            event.setGlobalDeploymentId(parameters.getGlobalEventId());
            eventService.publishEvent(event);
            LOG.info("Dispatched installation event to other cluster nodes...");
        }
    }

    @Override
    public void install(String repositoryCode, String extensionId, EasyExtensionActionParameters parameters) throws EasyCoreException {
        easyRepositoryService.validateRepositoryHash(repositoryCode);
        easyExtensionService.validateInstallation(repositoryCode, extensionId, true, true, false);
        easyExtensionService.installExtension(repositoryCode, extensionId, parameters);
    }

    @Override
    public void install(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        easyRepositoryService.validateRepositoryHash(easyExtension.getRepoCode());
        easyExtensionService.validateInstallation(easyExtension, true, true, false);
        easyExtensionService.installExtension(easyExtension, parameters);
    }

    @Override
    public void reinstallOnStartup() {
        if (configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_REINSTALL_ON_STARTUP_ENABLED, true)) {
            this.reinstallOnStartup(EasyExtensionActionParameters.instance().withStartup(true));
            if (clusterService.isClusteringEnabled()) {
                LOG.info("Dispatching startup event to other cluster nodes...");
                EasyStartupEvent event = new EasyStartupEvent();
                event.setClusterId(clusterService.getClusterId());
                eventService.publishEvent(event);
                LOG.info("Dispatched startup event to other cluster nodes...");
            }

        }
    }

    @Override
    public void reinstallOnStartup(EasyExtensionActionParameters parameters) {
        if (!startupReinstallRunning) {
            try {
                String defaultMediaStorageStrategy = configurationService.getConfiguration().getString(MEDIA_DEFAULT_STORAGE_STRATEGY);
                if (StringUtils.equals(defaultMediaStorageStrategy, CLOUD_AZURE_BLOB_STORAGE_STRATEGY)) {
                    easyCloudStorageSynchronizer.synchronizeFromBlobStorage(getInstalledBaseEasyDirectory());
                }
                startupReinstallRunning = true;
                easyExtensionService.installExtensions(easyExtensionService.getInstalledExtensions(), parameters);
            } finally {
                startupReinstallRunning = false;
            }
        }

    }

    private File getInstalledBaseEasyDirectory() {
        return Path.of(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY), EasyCoreConstants.BASE_INSTALLATION_DIR).toFile();
    }

    @Override
    public void uninstall(final String repositoryCode, final String extensionId,
                          final EasyExtensionActionParameters parameters) throws EasyCoreException {
        easyExtensionService.validateInstallation(repositoryCode, extensionId, false, false, true);
        easyExtensionService.uninstallExtension(repositoryCode, extensionId, parameters);
    }


    @Override
    public void uninstall(final EasyExtension easyExtension,
                          final EasyExtensionActionParameters parameters) throws EasyCoreException {
        easyExtensionService.validateInstallation(easyExtension, false, false, true);
        easyExtensionService.uninstallExtension(easyExtension, parameters);
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    public void setEasyExtensionDeploymentIdGenerator(KeyGenerator easyExtensionDeploymentIdGenerator) {
        this.easyExtensionDeploymentIdGenerator = easyExtensionDeploymentIdGenerator;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyCloudStorageSynchronizer(CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }
}
