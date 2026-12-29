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
import de.hybris.platform.core.Initialization;
import de.hybris.platform.servicelayer.cluster.ClusterService;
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

    private ClusterService clusterService;

    private String masterNodeGroup;

    @Override
    public String updateRepository(final String code) {
        LOG.info("Submitting update repository request...");
        final EasyEventModel event = easyEventService.createEvent(easyRepositoryService.getRepositoryByCode(code), EasyEventTypeEnum.UPDATE_REPOSITORY);
        easyEventProcessor.process(event);
        LOG.info("Submitted update repository request. Please track with event '{}'", event.getCode());
        return event.getCode();
    }

    @Override
    public String updateRepository(final String code, final boolean async) {
        String eventId;
        if (async) {
            eventId = this.updateRepository(code);
        } else {
            final EasyEventModel event = easyEventService.createEvent(easyRepositoryService.getRepositoryByCode(code), EasyEventTypeEnum.UPDATE_REPOSITORY);
            eventId = event.getCode();
            easyEventProcessor.processSynchronously(event);
        }
        return eventId;
    }

    @Override
    public String updateRepository(final String code, final String release, final boolean async) throws EasyCoreException {
        if (StringUtils.isNotBlank(release)) {
            final EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(code);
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
    public String install(final String repositoryCode, final String extensionId) throws EasyCoreException {
        return install(repositoryCode, extensionId, null, true);
    }

    @Override
    public String install(final String repositoryCode, final String extensionId, final Map<String, Object> configuration) throws EasyCoreException {
        return install(repositoryCode, extensionId, configuration, true);
    }

    @Override
    public String install(final String repositoryCode, final String extensionId, final Map<String, Object> configuration, final boolean async) throws EasyCoreException {
        if (!async) {
            assertSynchronousInstallationAllowed(extensionId);
        }

        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        LOG.debug("extension {} - installed? {} - configuration {}", extension.getId(), extension.getInstalled(), configuration);

        if(MapUtils.isNotEmpty(configuration)) {
            easyExtensionService.saveExtensionConfiguration(extension, configuration);
        }
        final EasyEventModel easyEvent = easyEventService.createEvent(extension, EasyEventTypeEnum.INSTALL_EXTENSION);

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
    public String reinstall(final String repositoryCode, final String extensionId) {
        LOG.info("Submitting reinstall extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        final EasyEventModel event = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.REINSTALL_EXTENSION);
        easyEventProcessor.process(event);
        final String eventId = event.getCode();
        LOG.info("Submitted reinstall extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String reinstall(final String repositoryCode, final String extensionId, final boolean async) {
        String eventId;
        if (async) {
            eventId = this.reinstall(repositoryCode, extensionId);
        } else {
            final EasyEventModel easyEvent = easyEventService.createEvent(easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId), EasyEventTypeEnum.REINSTALL_EXTENSION);
            eventId = easyEvent.getCode();
            easyEventProcessor.processSynchronously(easyEvent);
        }
        return eventId;
    }

    @Override
    public String uninstall(final String repositoryCode, final String extensionId) throws EasyCoreException {
        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        assertNotSystemLocked(extension);
        LOG.info("Submitting uninstall extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        final EasyEventModel easyEvent = easyEventService.createEvent(extension, EasyEventTypeEnum.UNINSTALL_EXTENSION);
        easyEventProcessor.process(easyEvent);
        final String eventId = easyEvent.getCode();
        LOG.info("Submitted uninstall extension request for repository '{}' and extension '{}'. Please track with event '{}'", repositoryCode, extensionId, eventId);
        return eventId;
    }

    @Override
    public String uninstall(final String repositoryCode, final String extensionId, final boolean async) throws EasyCoreException {
        String eventId;
        if (async) {
            eventId = this.uninstall(repositoryCode, extensionId);
        } else {
            final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
            assertNotSystemLocked(extension);
            LOG.info("Processing uninstall extension request for repository '{}' and extension '{}' synchronously...", repositoryCode, extensionId);
            final EasyEventModel easyEvent = easyEventService.createEvent(extension, EasyEventTypeEnum.UNINSTALL_EXTENSION);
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
     * @param extension the extension model (already fetched by the caller)
     * @throws EasyCoreException if the extension is system-locked
     */
    private void assertSynchronousInstallationAllowed(final String extensionId) throws EasyCoreException {
        // Only the master node copies the files. Another node would load the old ones, because it runs first in a synchronous call.
        // During an initialization there may be no other node.
        if (clusterService.isClusteringEnabled() && !clusterService.getClusterGroups().contains(masterNodeGroup) && !isInitializing()) {
            throw new EasyCoreException(String.format(
                    "Easy extension '%s' can't be installed synchronously on this node, because the node is not in the master node group '%s'. Install it asynchronously, or on a node of this group.",
                    extensionId, masterNodeGroup));
        }
    }

    protected boolean isInitializing() {
        return Initialization.isCurrentTenantInitializing();
    }

    private void assertNotSystemLocked(final EasyExtensionModel extension) throws EasyCoreException {
        if (null != extension && extension.getRepository() instanceof EasySystemGitRepositoryModel
                && configurationService.getConfiguration().getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true)) {
            throw new EasyCoreException(String.format(
                    "System extension '%s' cannot be uninstalled while system item locking is enabled.", extension.getId()));
        }
    }

    public void setEasyExtensionService(final EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyRepositoryService(final EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyEventProcessor(final EasyEventProcessor easyEventProcessor) {
        this.easyEventProcessor = easyEventProcessor;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setMasterNodeGroup(final String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

}
