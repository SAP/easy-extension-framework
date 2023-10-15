/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * The default implementation class for {@link EasyInstaller} to perform the following operations:
 * <ul>
 *     <li>Create update repository event</li>
 *     <li>Create installation/re-installation event</li>
 *     <li>Create uninstallation event</li>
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
     * The instance of {@link CloudStorageSynchronizer}
     */
    private CloudStorageSynchronizer easyCloudStorageSynchronizer;

    private EasyEventService easyEventService;

    private EasyConfigurationHelper easyConfigurationHelper;

    private EasyEventProcessor easyEventProcessor;


    @Override
    public String updateRepository(String code) {
        LOG.info("Submitting update repository request...");
        EasyEventModel event = easyEventService.createEvent(easyRepositoryService.getRepositoryByCode(code), EasyEventTypeEnum.UPDATE_REPOSITORY);
        easyEventProcessor.process(event);
        LOG.info("Submitted update repository request. Please track with event '{}'", event.getCode());
        return event.getCode();
    }

    @Override
    public String updateRepository(String code, boolean async) {
        String eventId;
            if (async) {
                eventId = this.updateRepository(code);
            } else {
                EasyEventModel event = easyEventService.createEvent(easyRepositoryService.getRepositoryByCode(code), EasyEventTypeEnum.UPDATE_REPOSITORY);
                eventId = event.getCode();
                easyEventProcessor.processSynchronously(event);
            }
        return eventId;
    }

    @Override
    public String install(String repositoryCode, String extensionId) throws EasyCoreException {
        LOG.info("Submitting install extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        EasyEventModel event = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.REINSTALL_EXTENSION);
        easyEventProcessor.process(event);
        String eventId = event.getCode();
        LOG.info("Submitted install extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String install(String repositoryCode, String extensionId, boolean async) throws EasyCoreException {
        String eventId;
        if (async) {
            eventId = this.install(repositoryCode, extensionId);
        } else {
            EasyEventModel easyEvent = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.INSTALL_EXTENSION);
            eventId = easyEvent.getCode();

            easyEventProcessor.processSynchronously(easyEvent);
        }
        return eventId;
    }

    @Override
    public String reinstall(String repositoryCode, String extensionId) throws EasyCoreException {
        LOG.info("Submitting reinstall extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        EasyEventModel event = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.REINSTALL_EXTENSION);
        easyEventProcessor.process(event);
        String eventId = event.getCode();
        LOG.info("Submitted reinstall extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String reinstall(String repositoryCode, String extensionId, boolean async) throws EasyCoreException {
        String eventId;
        if (async) {
            eventId = this.reinstall(repositoryCode, extensionId);
        } else {
            EasyEventModel easyEvent = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.REINSTALL_EXTENSION);
            eventId = easyEvent.getCode();
            easyEventProcessor.processSynchronously(easyEvent);
        }
        return eventId;
    }

    @Override
    public void reinstallOnStartup() {
        LOG.info("Submitting re-installation for startup.");
        if (easyConfigurationHelper.isAzureBlobMediaStorageStrategyUsed()) {
            easyCloudStorageSynchronizer.synchronizeFromBlobStorage(easyConfigurationHelper.getInstalledBaseEasyDirectory());
        }
        List<EasyEventModel> events = easyEventService.createStartupEvents(easyExtensionService.getInstalledExtensions());
        events.forEach(easyEventProcessor::processSynchronously);
        LOG.info("Submitted re-installation for startup.");
    }

    @Override
    public String uninstall(final String repositoryCode, final String extensionId) throws EasyCoreException {
        LOG.info("Submitting uninstall extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        EasyEventModel easyEvent = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.UNINSTALL_EXTENSION);
        easyEventProcessor.process(easyEvent);
        String eventId = easyEvent.getCode();
        LOG.info("Submitted uninstall extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String uninstall(String repositoryCode, String extensionId, boolean async) throws EasyCoreException {
        String eventId;
        if (async) {
            eventId = this.uninstall(repositoryCode, extensionId);
        } else {
            LOG.info("Processing uninstall extension request for repository '{}' and extension '{}' synchronously...", repositoryCode, extensionId);
            EasyEventModel easyEvent = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.UNINSTALL_EXTENSION);
            easyEventProcessor.processSynchronously(easyEvent);
            eventId = easyEvent.getCode();
            LOG.info("Processed uninstall extension request for repository '{}' and extension '{}'.", repositoryCode, extensionId);
        }
        return eventId;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyCloudStorageSynchronizer(CloudStorageSynchronizer easyCloudStorageSynchronizer) {
        this.easyCloudStorageSynchronizer = easyCloudStorageSynchronizer;
    }

    public void setEasyEventService(EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyConfigurationHelper(EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }

    public void setEasyEventProcessor(EasyEventProcessor easyEventProcessor) {
        this.easyEventProcessor = easyEventProcessor;
    }
}
