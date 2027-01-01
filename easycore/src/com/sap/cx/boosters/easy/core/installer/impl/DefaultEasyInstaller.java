/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentChecker;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionPrerequisitesChecker;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlan;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlanner;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.core.Initialization;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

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

    private static final int MAX_REASON_LENGTH = 300;

    private static final String HIDDEN = "***";

    /**
     * The login in an address, and its parameters: both can have a token
     */
    private static final Pattern URL_LOGIN = Pattern.compile("(?<=://)\\S*@");

    private static final Pattern URL_PARAMETERS = Pattern.compile("(://[^\\s?]*)\\?\\S*");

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

    private EasyRepositoryOperationPlanner easyRepositoryOperationPlanner;

    private EasyExtensionContentChecker easyExtensionContentChecker;

    private EasyExtensionPrerequisitesChecker easyExtensionPrerequisitesChecker;

    @Override
    public String updateRepository(final String code) {
        LOG.info("Submitting update repository request...");
        final EasyEventModel event = easyEventService.createEvent(easyRepositoryService.getRepositoryByCode(code), EasyEventTypeEnum.UPDATE_REPOSITORY);
        easyEventProcessor.process(event);
        LOG.info("Submitted update repository request. Please track with event '{}'", event.getCode());
        return event.getCode();
    }

    @Override
    public String updateRepository(final String code, final boolean async) throws EasyCoreException {
        String eventId;
        if (async) {
            eventId = this.updateRepository(code);
        } else {
            final EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(code);
            final EasyEventModel event = easyEventService.createEvent(repository, EasyEventTypeEnum.UPDATE_REPOSITORY);
            eventId = event.getCode();
            try {
                easyEventProcessor.processSynchronously(event);
            } catch (final EasySystemException exception) {
                // Without the cause, which is in the log already
                final EasyCoreException failure = new EasyCoreException(getReason(exception, repository, eventId));
                failure.setEventId(eventId);
                throw failure;
            }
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

        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        LOG.debug("extension {} - installed? {} - configuration {}", extension.getId(), extension.getInstalled(), configuration);

        if(MapUtils.isNotEmpty(configuration)) {
            easyExtensionService.saveExtensionConfiguration(extension, configuration);
        }
        final EasyEventModel easyEvent = easyEventService.createEvent(extension, EasyEventTypeEnum.INSTALL_EXTENSION);

        LOG.debug("Submitting install extension request for repository '{}' and extension '{}'...", repositoryCode, extensionId);
        final boolean startOnMasterNode = !async && isMasterNodeNeeded();
        if (startOnMasterNode) {
            LOG.warn("Easy extension '{}' is installed asynchronously, because this node is not in the master node group '{}'. Please track with event '{}'", extensionId, masterNodeGroup, easyEvent.getCode());
        }
        if (async || startOnMasterNode) {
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

    @Override
    public String installRepository(final String repositoryCode, final Map<String, Map<String, Object>> configurations, final Set<String> excludedExtensions, final boolean async) throws EasyCoreException {
        final EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(repositoryCode);
        // Before the configurations are saved, because they are not saved for a repository that does not allow this
        easyRepositoryOperationPlanner.assertAllowed(repository);
        this.saveConfigurations(repository, MapUtils.emptyIfNull(configurations), excludedExtensions);
        return this.processRepository(repository, EasyEventTypeEnum.INSTALL_REPOSITORY, excludedExtensions, async);
    }

    @Override
    public String reinstallRepository(final String repositoryCode, final boolean async) throws EasyCoreException {
        return this.processRepository(easyRepositoryService.getRepositoryByCode(repositoryCode), EasyEventTypeEnum.REINSTALL_REPOSITORY, Set.of(), async);
    }

    @Override
    public String uninstallRepository(final String repositoryCode, final boolean async) throws EasyCoreException {
        return this.processRepository(easyRepositoryService.getRepositoryByCode(repositoryCode), EasyEventTypeEnum.UNINSTALL_REPOSITORY, Set.of(), async);
    }

    @Override
    public void checkInstallation(final String repositoryCode, final String extensionId) {
        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        final List<String> problems = new ArrayList<>(easyExtensionPrerequisitesChecker.findSystemProblems(extension));
        problems.addAll(easyExtensionPrerequisitesChecker.findMissingExtensions(extension));
        try {
            easyExtensionContentChecker.check(extension);
        } catch (final ValidationException exception) {
            problems.add(exception.getMessage());
        }
        if (!problems.isEmpty()) {
            throw new ValidationException(String.join(" ", problems));
        }
    }

    /**
     * An extension that is left out, or that is installed and has no newer revision, is not installed, so it keeps its configuration.
     */
    private void saveConfigurations(final EasyRepositoryModel repository, final Map<String, Map<String, Object>> configurations, final Set<String> excludedExtensions) throws EasyCoreException {
        final Map<String, EasyExtensionModel> extensions = new HashMap<>();
        CollectionUtils.emptyIfNull(repository.getExtensions()).forEach(extension -> extensions.put(extension.getId(), extension));
        final List<String> unknown = configurations.keySet().stream().filter(id -> !extensions.containsKey(id)).sorted().toList();
        if (!unknown.isEmpty()) {
            throw new EasyCoreException(String.format("There are configurations for extensions that repository '%s' does not have: %s", repository.getCode(), String.join(", ", unknown)));
        }
        for (final Map.Entry<String, Map<String, Object>> entry : configurations.entrySet()) {
            final EasyExtensionModel extension = extensions.get(entry.getKey());
            if (!excludedExtensions.contains(extension.getId()) && easyRepositoryOperationPlanner.isInstallationNeeded(extension)) {
                easyExtensionService.saveExtensionConfiguration(extension, entry.getValue());
            } else {
                LOG.info("Easy extension '{}' is left out or has no newer revision, and keeps its configuration.", extension.getId());
            }
        }
    }

    /**
     * The first line of the error, without the login and the secret of the repository: Git names the address in its errors.
     */
    private static String getReason(final EasySystemException exception, final EasyRepositoryModel repository, final String eventId) {
        String reason = StringUtils.trimToEmpty(exception.getMessage()).lines().findFirst().orElse("");
        if (reason.isEmpty()) {
            return String.format("The repository could not be updated. See the log of event '%s'.", eventId);
        }
        reason = URL_LOGIN.matcher(reason).replaceAll("");
        reason = URL_PARAMETERS.matcher(reason).replaceAll("$1");
        if (repository instanceof EasyGitRepositoryModel gitRepository) {
            final String secret = StringUtils.trimToEmpty(gitRepository.getSecret());
            reason = StringUtils.replace(reason, secret, HIDDEN);
            reason = hideLogin(reason, StringUtils.trimToEmpty(gitRepository.getLogin()));
        }
        return StringUtils.abbreviate(reason, MAX_REASON_LENGTH);
    }

    /**
     * Only whole words, because a login such as "git" is also a part of other words.
     */
    private static String hideLogin(final String text, final String login) {
        return login.isEmpty() ? text : text.replaceAll("(?<!\\w)" + Pattern.quote(login) + "(?!\\w)", HIDDEN);
    }

    private String processRepository(final EasyRepositoryModel repository, final EasyEventTypeEnum type, final Set<String> excludedExtensions, final boolean async) throws EasyCoreException {
        final EasyRepositoryOperationPlan plan = easyRepositoryOperationPlanner.plan(repository, type, excludedExtensions);
        if (!plan.problems().isEmpty()) {
            throw new EasyCoreException(String.join(" ", plan.messages()));
        }
        final EasyEventModel event = easyEventService.createRepositoryOperationEvent(repository, type, plan.extensions().stream().map(EasyExtensionModel::getId).toList());
        if (async || isMasterNodeNeeded()) {
            easyEventProcessor.process(event);
            LOG.info("Submitted event '{}' of type '{}' for all extensions of repository '{}'.", event.getCode(), type, repository.getCode());
        } else {
            easyEventProcessor.processSynchronously(event);
            LOG.info("Processed event '{}' of type '{}' for all extensions of repository '{}'.", event.getCode(), type, repository.getCode());
        }
        return event.getCode();
    }

    /**
     * Only the master node copies the files. Another node would load the old ones, because it runs first in a synchronous call.
     * During an initialization there may be no other node.
     */
    private boolean isMasterNodeNeeded() {
        return clusterService.isClusteringEnabled() && !clusterService.getClusterGroups().contains(masterNodeGroup) && !isInitializing();
    }

    protected boolean isInitializing() {
        return Initialization.isCurrentTenantInitializing();
    }

    /**
     * Prevents uninstalling an extension that belongs to a system repository ({@link EasySystemGitRepositoryModel}) while
     * system item locking is enabled. Install/reinstall/version-update remain allowed.
     *
     * @param extension the extension model (already fetched by the caller)
     * @throws EasyCoreException if the extension is system-locked
     */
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

    public void setEasyRepositoryOperationPlanner(final EasyRepositoryOperationPlanner easyRepositoryOperationPlanner) {
        this.easyRepositoryOperationPlanner = easyRepositoryOperationPlanner;
    }

    public void setEasyExtensionPrerequisitesChecker(final EasyExtensionPrerequisitesChecker easyExtensionPrerequisitesChecker) {
        this.easyExtensionPrerequisitesChecker = easyExtensionPrerequisitesChecker;
    }

    public void setEasyExtensionContentChecker(final EasyExtensionContentChecker easyExtensionContentChecker) {
        this.easyExtensionContentChecker = easyExtensionContentChecker;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

}
