/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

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

    private EasyEventService easyEventService;

    private EasyEventProcessor easyEventProcessor;

    private ConfigurationService configurationService;

    private ModelService modelService;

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
    public String updateRepository(String code, String release, boolean async) throws EasyCoreException {
        if (StringUtils.isNotBlank(release)) {
            EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(code);
            if (repository instanceof EasySystemGitRepositoryModel systemRepository) {
                systemRepository.setRelease(release);
                modelService.save(systemRepository);
                LOG.info("Set release '{}' on system repository '{}' prior to update.", release, code);
            } else {
                throw new EasyCoreException("Release selection is only supported for system repositories.");
            }
        }
        return updateRepository(code, async);
    }

    @Override
    public String install(String repositoryCode, String extensionId) throws EasyCoreException {
        return install(repositoryCode, extensionId, null, true);
    }

    @Override
    public String install(String repositoryCode, String extensionId, Map<String, Object> configuration) throws EasyCoreException {
        return install(repositoryCode, extensionId, configuration, true);
    }

    @Override
    public String install(String repositoryCode, String extensionId, Map<String, Object> configuration, boolean async) throws EasyCoreException {

        EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        LOG.debug("extension {} - installed? {} - configuration {}", extension.getId(), extension.getInstalled(), configuration);

        if(MapUtils.isNotEmpty(configuration)) {
            easyExtensionService.saveExtensionConfiguration(extension, configuration);
        }
        EasyEventModel easyEvent = easyEventService.createEvent(extension, EasyEventTypeEnum.INSTALL_EXTENSION);

        LOG.debug("Submitting install extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        if (async) {
            easyEventProcessor.process(easyEvent);
            LOG.debug("Submitted install extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, easyEvent.getCode());
        } else {
            easyEventProcessor.processSynchronously(easyEvent);
        }

        return easyEvent.getCode();
    }

    @Override
    public String reinstall(String repositoryCode, String extensionId) {
        LOG.info("Submitting reinstall extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        EasyEventModel event = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.REINSTALL_EXTENSION);
        easyEventProcessor.process(event);
        String eventId = event.getCode();
        LOG.info("Submitted reinstall extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String reinstall(String repositoryCode, String extensionId, boolean async) {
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
    public String uninstall(final String repositoryCode, final String extensionId) throws EasyCoreException {
        assertNotSystemLocked(repositoryCode, extensionId);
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
            assertNotSystemLocked(repositoryCode, extensionId);
            LOG.info("Processing uninstall extension request for repository '{}' and extension '{}' synchronously...", repositoryCode, extensionId);
            EasyEventModel easyEvent = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.UNINSTALL_EXTENSION);
            easyEventProcessor.processSynchronously(easyEvent);
            eventId = easyEvent.getCode();
            LOG.info("Processed uninstall extension request for repository '{}' and extension '{}'.", repositoryCode, extensionId);
        }
        return eventId;
    }

    /**
     * Prevents uninstalling an extension that belongs to a system repository ({@link EasySystemGitRepositoryModel}) while
     * system item locking is enabled. Install/reinstall/version-update remain allowed.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @throws EasyCoreException if the extension is system-locked
     */
    private void assertNotSystemLocked(final String repositoryCode, final String extensionId) throws EasyCoreException {
        EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        if (null != extension && extension.getRepository() instanceof EasySystemGitRepositoryModel
                && configurationService.getConfiguration().getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)) {
            throw new EasyCoreException(String.format(
                    "System extension '%s' cannot be uninstalled while system item locking is enabled.", extensionId));
        }
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyEventService(EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyEventProcessor(EasyEventProcessor easyEventProcessor) {
        this.easyEventProcessor = easyEventProcessor;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

}
