/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.Date;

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
     * The instance of {@link UserService}
     */
    private UserService userService;

    /**
     * The instance of {@link KeyGenerator}
     */
    private KeyGenerator easyEventIdGenerator;

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    /**
     * The instance of {@link ModelService}
     */
    private ModelService modelService;

    /**
     * The instance of {@link CloudStorageSynchronizer}
     */
    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private ClusterService clusterService;

    private boolean startupReinstallRunning = false;

    @Override
    public String updateRepository(String code) throws EasyCoreException {
        LOG.info("Submitting update repository request...");
        EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(code);
        easyRepositoryService.validateRepositoryHash(repository);
        EasyEventModel easyEvent = createNewEasyEvent(repository, null);
        easyEvent.setType(EasyEventTypeEnum.UPDATE_REPOSITORY);
        modelService.save(easyEvent);
        EasyExtensionEvent event = new EasyExtensionEvent();
        event.setEventId(easyEvent.getCode());
        event.setLocalNodeOnly(true);
        eventService.publishEvent(event);
        LOG.info("Submitted update repository request. Please track with event '{}'", event.getEventId());
        return easyEvent.getCode();
    }

    @Override
    public String updateRepository(String code, boolean async) throws EasyCoreException {
        if(async){
            return this.updateRepository(code);
        }else{
            EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(code);
            easyRepositoryService.validateRepositoryHash(repository);
            EasyEventModel easyEvent = createNewEasyEvent(repository, null);
            easyEvent.setType(EasyEventTypeEnum.UPDATE_REPOSITORY);
            modelService.save(easyEvent);
            EasyLocalEventModel localEventModel = modelService.create(EasyLocalEventModel.class);
            if(clusterService.isClusteringEnabled()){
                localEventModel.setNodeId(String.valueOf(clusterService.getClusterId()));
            }else{
                localEventModel.setNodeId(String.valueOf(0));
            }
            localEventModel.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, easyEvent.getCode(), localEventModel.getNodeId()));
            localEventModel.setStart(new Date());
            localEventModel.setGlobalEvent(easyEvent);
            modelService.save(localEventModel);
            easyRepositoryService.updateRepository(easyEvent.getRepository(), localEventModel.getCode(), true);
            if(clusterService.isClusteringEnabled()) {
                EasyExtensionEvent event = new EasyExtensionEvent();
                event.setLocalNodeOnly(false);
                event.setEventId(easyEvent.getCode());
                eventService.publishEvent(event);
            }
            return easyEvent.getCode();
        }
    }

    private EasyEventModel createNewEasyEvent(EasyRepositoryModel repository, String extensionId) {
        EasyEventModel easyEvent = modelService.create(EasyEventModel.class);
        easyEvent.setCode(easyEventIdGenerator.generate().toString());
        easyEvent.setRepository(repository);
        if (null != extensionId) {
            easyEvent.setExtension(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repository.getCode(), extensionId));
        }
        easyEvent.setStart(new Date());
        easyEvent.setUser(userService.getCurrentUser());
        return easyEvent;
    }

    @Override
    public String install(String repositoryCode, String extensionId) throws EasyCoreException {
        LOG.info("Submitting install extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        String eventId = submitExtensionEvent(repositoryCode, extensionId, EasyEventTypeEnum.INSTALL_EXTENSION);
        LOG.info("Submitted install extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String install(String repositoryCode, String extensionId, boolean async) throws EasyCoreException {
        if(async){
            return this.install(repositoryCode, extensionId);
        }else{
            EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
            easyRepositoryService.validateRepositoryHash(repository);
            EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId);
            easyEvent.setType(EasyEventTypeEnum.INSTALL_EXTENSION);
            modelService.save(easyEvent);
            EasyLocalEventModel localEventModel = modelService.create(EasyLocalEventModel.class);

            if(clusterService.isClusteringEnabled()){
                localEventModel.setNodeId(String.valueOf(clusterService.getClusterId()));
            }else{
                localEventModel.setNodeId(String.valueOf(0));
            }
            localEventModel.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, easyEvent.getCode(), localEventModel.getNodeId()));
            localEventModel.setStart(new Date());
            localEventModel.setGlobalEvent(easyEvent);
            modelService.save(localEventModel);
            EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                    .withInitScriptEnabled(true).withInitPropertiesEnabled(true).withInitImpexEnabled(true)
                    .withLoadBeansEnabled(true).withLocalEventId(localEventModel.getCode());
            easyExtensionService.installExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
            if(clusterService.isClusteringEnabled()) {
                EasyExtensionEvent event = new EasyExtensionEvent();
                event.setLocalNodeOnly(false);
                event.setEventId(easyEvent.getCode());
                eventService.publishEvent(event);
            }
            return easyEvent.getCode();
        }
    }

    @Override
    public String reinstall(String repositoryCode, String extensionId) throws EasyCoreException {
        LOG.info("Submitting reinstall extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        String eventId = submitExtensionEvent(repositoryCode, extensionId, EasyEventTypeEnum.REINSTALL_EXTENSION);
        LOG.info("Submitted reinstall extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String reinstall(String repositoryCode, String extensionId, boolean async) throws EasyCoreException {
        if(async){
            return this.reinstall(repositoryCode, extensionId);
        }else{
            EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
            easyRepositoryService.validateRepositoryHash(repository);
            EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId);
            easyEvent.setType(EasyEventTypeEnum.REINSTALL_EXTENSION);
            modelService.save(easyEvent);
            EasyLocalEventModel localEventModel = modelService.create(EasyLocalEventModel.class);
            if(clusterService.isClusteringEnabled()){
                localEventModel.setNodeId(String.valueOf(clusterService.getClusterId()));
            }else{
                localEventModel.setNodeId(String.valueOf(0));
            }
            localEventModel.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, easyEvent.getCode(), localEventModel.getNodeId()));
            localEventModel.setStart(new Date());
            localEventModel.setGlobalEvent(easyEvent);
            modelService.save(localEventModel);
            EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                    .withInitScriptEnabled(true).withInitPropertiesEnabled(true).withReinstall(true)
                    .withLoadBeansEnabled(true).withLocalEventId(localEventModel.getCode());
            easyExtensionService.installExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
            if(clusterService.isClusteringEnabled()) {
                EasyExtensionEvent event = new EasyExtensionEvent();
                event.setLocalNodeOnly(false);
                event.setEventId(easyEvent.getCode());
                eventService.publishEvent(event);
            }
            return easyEvent.getCode();
        }
    }

    private String submitExtensionEvent(String repositoryCode, String extensionId, EasyEventTypeEnum eventType) throws EasyCoreException {
        EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
        if (eventType == EasyEventTypeEnum.INSTALL_EXTENSION) {
            easyRepositoryService.validateRepositoryHash(repository);
            easyExtensionService.validateInstallation(repositoryCode, extensionId, true, true, false);
        } else {
            easyExtensionService.validateInstallation(repositoryCode, extensionId, false, false, true);
        }
        EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId);
        easyEvent.setType(eventType);
        modelService.save(easyEvent);
        EasyExtensionEvent event = new EasyExtensionEvent();
        event.setEventId(easyEvent.getCode());
        event.setLocalNodeOnly(true);
        eventService.publishEvent(event);
        return event.getEventId();
    }

    @Override
    public void reinstallOnStartup() {
        if (!startupReinstallRunning) {
            try {
                String defaultMediaStorageStrategy = configurationService.getConfiguration().getString(MEDIA_DEFAULT_STORAGE_STRATEGY);
                if (StringUtils.equals(defaultMediaStorageStrategy, CLOUD_AZURE_BLOB_STORAGE_STRATEGY)) {
                    easyCloudStorageSynchronizer.synchronizeFromBlobStorage(getInstalledBaseEasyDirectory());
                }
                startupReinstallRunning = true;
                easyExtensionService.installExtensions(easyExtensionService.getInstalledExtensions(), EasyExtensionActionParameters.instance().withStartup(true));
            } finally {
                startupReinstallRunning = false;
            }
        }

    }

    private File getInstalledBaseEasyDirectory() {
        return Path.of(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY), EasyCoreConstants.BASE_INSTALLATION_DIR).toFile();
    }

    @Override
    public String uninstall(final String repositoryCode, final String extensionId) throws EasyCoreException {
        LOG.info("Submitting uninstall extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        String eventId = submitExtensionEvent(repositoryCode, extensionId, EasyEventTypeEnum.UNINSTALL_EXTENSION);
        LOG.info("Submitted uninstall extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String uninstall(String repositoryCode, String extensionId, boolean async) throws EasyCoreException {
        if(async){
            return this.uninstall(repositoryCode, extensionId);
        }else{
            EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
            easyRepositoryService.validateRepositoryHash(repository);
            EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId);
            easyEvent.setType(EasyEventTypeEnum.UNINSTALL_EXTENSION);
            modelService.save(easyEvent);
            EasyLocalEventModel localEventModel = modelService.create(EasyLocalEventModel.class);
            if(clusterService.isClusteringEnabled()){
                localEventModel.setNodeId(String.valueOf(clusterService.getClusterId()));
            }else{
                localEventModel.setNodeId(String.valueOf(0));
            }
            localEventModel.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, easyEvent.getCode(), localEventModel.getNodeId()));
            localEventModel.setStart(new Date());
            localEventModel.setGlobalEvent(easyEvent);
            modelService.save(localEventModel);
            EasyExtensionActionParameters parameters =
                    EasyExtensionActionParameters.instance().withUninstall(true).withLocalEventId(localEventModel.getCode());
            easyExtensionService.uninstallExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
            if(clusterService.isClusteringEnabled()) {
                EasyExtensionEvent event = new EasyExtensionEvent();
                event.setLocalNodeOnly(false);
                event.setEventId(easyEvent.getCode());
                eventService.publishEvent(event);
            }
            return easyEvent.getCode();
        }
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

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    public void setEasyEventIdGenerator(KeyGenerator easyEventIdGenerator) {
        this.easyEventIdGenerator = easyEventIdGenerator;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyCloudStorageSynchronizer(CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }
}
