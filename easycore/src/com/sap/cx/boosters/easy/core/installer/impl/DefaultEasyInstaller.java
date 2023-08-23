/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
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
     * The constant PROCESSING_EVENT
     */
    private static final String PROCESSING_EVENT = "Processing event '{}' ";

    /**
     * The constant PROCESSED_EVENT
     */
    private static final String PROCESSED_EVENT = "Processed event '{}' ";

    /**
     * The constant ERROR_OCCURRED
     */
    private static final String ERROR_OCCURRED = "Error occurred";

    private static final String[] CLOUD_PORTAL_ASPECTS = {"backoffice", "backgroundProcessing", "api", "accstorefront"};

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

    /**
     * The instance of {@link ClusterService}
     */
    private ClusterService clusterService;

    /**
     * The flag startupReinstallRunning
     */
    private boolean startupReinstallRunning = false;

    private EasyEventLogger easyEventLogger;

    @Override
    public String updateRepository(String code) throws EasyCoreException {
        LOG.info("Submitting update repository request...");
        EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(code);
        easyRepositoryService.validateRepositoryHash(repository);
        EasyEventModel easyEvent = createNewEasyEvent(repository, null, EasyEventTypeEnum.UPDATE_REPOSITORY);
        EasyExtensionEvent event = new EasyExtensionEvent();
        event.setEventId(easyEvent.getCode());
        event.setLocalNodeOnly(true);
        eventService.publishEvent(event);
        LOG.info("Submitted update repository request. Please track with event '{}'", event.getEventId());
        return easyEvent.getCode();
    }

    @Override
    public String updateRepository(String code, boolean async) throws EasyCoreException {
        String eventId = null;
        try {
            if (async) {
                eventId = this.updateRepository(code);
            } else {
                EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(code);
                easyRepositoryService.validateRepositoryHash(repository);
                EasyEventModel easyEvent = createNewEasyEvent(repository, null, EasyEventTypeEnum.UPDATE_REPOSITORY);
                eventId = easyEvent.getCode();
                LOG.info(PROCESSING_EVENT, eventId);
                EasyLocalEventModel localEvent = createLocalEvent(easyEvent);
                easyRepositoryService.updateRepository(easyEvent.getRepository(), localEvent.getCode(), true);
                dispatchEventToCluster(eventId);
                LOG.info(PROCESSED_EVENT, eventId);
            }
        } catch (EasyCoreException exception) {
            exception.setEventId(eventId);
            throw exception;
        } catch (RuntimeException exception) {
            throw new EasyCoreException(ERROR_OCCURRED, eventId, exception);
        }
        return eventId;
    }

    private void dispatchEventToCluster(String eventId) {
        if (clusterService.isClusteringEnabled()) {
            LOG.info("Dispatching event to other cluster nodes...");
            EasyExtensionEvent event = new EasyExtensionEvent();
            event.setLocalNodeOnly(false);
            event.setEventId(eventId);
            eventService.publishEvent(event);
            LOG.info("Dispatched event to other cluster nodes...");
        }
    }

    private <T extends ItemModel> void setNodeInfo(T event) {
        if (clusterService.isClusteringEnabled()) {
            setNodeId(event, String.valueOf(clusterService.getClusterId()));
            if (CollectionUtils.isNotEmpty(clusterService.getClusterGroups())) {
                setNodeType(event, getNodeTypeForClusterGroups(clusterService.getClusterGroups()));
            }
        } else {
            setNodeId(event, String.valueOf(0));
            setNodeType(event, EasyCoreConstants.LOCAL);
        }
    }

    private String getNodeTypeForClusterGroups(Collection<String> nodeGroups) {
        String nodeType = null;
        for (String aspect : CLOUD_PORTAL_ASPECTS) {
            if (nodeGroups.contains(aspect)) {
                nodeType = aspect;
                break;
            }
        }
        if (null == nodeType) {
            nodeType = nodeGroups.iterator().next();
        }
        return nodeType;
    }

    private <T extends ItemModel> void setNodeId(T model, String nodeId) {
        if (model instanceof EasyEventModel event) {
            event.setMasterNodeId(nodeId);
        } else if (model instanceof EasyLocalEventModel event) {
            event.setNodeId(nodeId);
        }
    }

    private <T extends ItemModel> void setNodeType(T model, String type) {
        if (model instanceof EasyEventModel event) {
            event.setMasterNodeType(type);
        } else if (model instanceof EasyLocalEventModel event) {
            event.setNodeType(type);
        }
    }

    private EasyEventModel createNewEasyEvent(EasyRepositoryModel repository, String extensionId, EasyEventTypeEnum type) throws EasyCoreException {
        if (null != extensionId) {
            var latestEvent = easyEventLogger.getLatestEvent(repository.getCode(), extensionId);
            if (null != latestEvent && latestEvent.getStatus() == EasyEventStatusType.RUNNING) {
                throw new EasyCoreException("An existing event is already running. Please wait till the existing event finishes.");
            }
        }
        EasyEventModel easyEvent = modelService.create(EasyEventModel.class);
        easyEvent.setCode(easyEventIdGenerator.generate().toString());
        easyEvent.setRepository(repository);
        easyEvent.setType(type);
        setNodeInfo(easyEvent);
        if (clusterService.isClusteringEnabled()) {
            var pingHandler = PingBroadcastHandler.getInstance();
            var nodes = pingHandler.getNodes();
            easyEvent.setClusterSizeOnEventCreation(CollectionUtils.size(nodes));
        }
        if (null != extensionId) {
            var extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repository.getCode(), extensionId);
            easyEvent.setExtension(extension);
            populateRevisionAndVersionForEvent(type, easyEvent, extension);
        }
        easyEvent.setStart(new Date());
        easyEvent.setUser(userService.getCurrentUser());
        modelService.save(easyEvent);
        return easyEvent;
    }

    private void populateRevisionAndVersionForEvent(EasyEventTypeEnum type, EasyEventModel easyEvent, EasyExtensionModel extension) {
        if (type == EasyEventTypeEnum.UNINSTALL_EXTENSION || type == EasyEventTypeEnum.REINSTALL_EXTENSION) {
            easyEvent.setRepositoryRevision(extension.getRevision().get(ExtensionVersionType.INSTALLED));
            easyEvent.setExtensionVersion(extension.getVersion().get(ExtensionVersionType.INSTALLED));
        } else {
            easyEvent.setRepositoryRevision(extension.getRevision().get(ExtensionVersionType.AVAILABLE));
            easyEvent.setExtensionVersion(extension.getVersion().get(ExtensionVersionType.AVAILABLE));
        }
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
        String eventId = null;
        try {
            if (async) {
                eventId = this.install(repositoryCode, extensionId);
            } else {
                EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
                easyRepositoryService.validateRepositoryHash(repository);
                EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId, EasyEventTypeEnum.INSTALL_EXTENSION);
                eventId = easyEvent.getCode();
                LOG.info(PROCESSING_EVENT, eventId);
                EasyLocalEventModel localEvent = createLocalEvent(easyEvent);
                EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                        .withInitScriptEnabled(true).withInitPropertiesEnabled(true).withInitImpexEnabled(true)
                        .withLoadBeansEnabled(true).withLocalEventId(localEvent.getCode());
                easyExtensionService.installExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
                dispatchEventToCluster(eventId);
                LOG.info(PROCESSED_EVENT, eventId);
            }
        } catch (EasyCoreException exception) {
            exception.setEventId(eventId);
            throw exception;
        } catch (Exception exception) {
            throw new EasyCoreException(ERROR_OCCURRED, eventId, exception);
        }
        return eventId;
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
        String eventId = null;
        try {
            if (async) {
                eventId = this.reinstall(repositoryCode, extensionId);
            } else {
                EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
                easyRepositoryService.validateRepositoryHash(repository);
                EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId, EasyEventTypeEnum.REINSTALL_EXTENSION);
                eventId = easyEvent.getCode();
                LOG.info(PROCESSING_EVENT, eventId);
                EasyLocalEventModel localEventModel = createLocalEvent(easyEvent);
                EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                        .withInitScriptEnabled(true).withInitPropertiesEnabled(true).withReinstall(true)
                        .withLoadBeansEnabled(true).withLocalEventId(localEventModel.getCode());
                easyExtensionService.installExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
                dispatchEventToCluster(eventId);
                LOG.info(PROCESSED_EVENT, eventId);
            }
        } catch (EasyCoreException exception) {
            exception.setEventId(eventId);
            throw exception;
        } catch (Exception exception) {
            throw new EasyCoreException(ERROR_OCCURRED, eventId, exception);
        }
        return eventId;
    }

    private String submitExtensionEvent(String repositoryCode, String extensionId, EasyEventTypeEnum eventType) throws EasyCoreException {
        EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
        if (eventType == EasyEventTypeEnum.INSTALL_EXTENSION) {
            easyRepositoryService.validateRepositoryHash(repository);
            easyExtensionService.validateInstallation(repositoryCode, extensionId, true, true, false);
        } else if (eventType == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            easyExtensionService.validateUnInstallation(repositoryCode, extensionId);
        } else {
            easyExtensionService.validateInstallation(repositoryCode, extensionId, false, false, true);
        }
        EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId, eventType);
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
        String eventId = null;
        try {
            if (async) {
                eventId = this.uninstall(repositoryCode, extensionId);
            } else {
                EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
                easyRepositoryService.validateRepositoryHash(repository);
                EasyEventModel easyEvent = createNewEasyEvent(repository, extensionId, EasyEventTypeEnum.UNINSTALL_EXTENSION);
                eventId = easyEvent.getCode();
                LOG.info(PROCESSING_EVENT, eventId);
                EasyLocalEventModel localEventModel = createLocalEvent(easyEvent);
                EasyExtensionActionParameters parameters =
                        EasyExtensionActionParameters.instance().withUninstall(true).withLocalEventId(localEventModel.getCode());
                easyExtensionService.uninstallExtension(easyEvent.getRepository().getCode(), easyEvent.getExtension().getId(), parameters);
                dispatchEventToCluster(eventId);
                LOG.info(PROCESSED_EVENT, eventId);
            }
        } catch (EasyCoreException exception) {
            exception.setEventId(eventId);
            throw exception;
        } catch (Exception exception) {
            throw new EasyCoreException(ERROR_OCCURRED, eventId, exception);
        }
        return eventId;
    }

    private EasyLocalEventModel createLocalEvent(EasyEventModel easyEvent) {
        EasyLocalEventModel localEventModel = modelService.create(EasyLocalEventModel.class);
        setNodeInfo(localEventModel);
        localEventModel.setCode(String.format(EasyCoreConstants.LOCAL_EVENT_CODE_FORMAT, easyEvent.getCode(), localEventModel.getNodeId()));
        localEventModel.setStart(new Date());
        localEventModel.setGlobalEvent(easyEvent);
        modelService.save(localEventModel);
        return localEventModel;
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

    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }
}
