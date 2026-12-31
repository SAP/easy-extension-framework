/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyDependencies;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProcessor;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * The default implementation of {@link EasyRepositoryOperationProcessor}
 */
public class DefaultEasyRepositoryOperationProcessor implements EasyRepositoryOperationProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyRepositoryOperationProcessor.class);

    private static final EasyExtensionTaskType TASK = EasyExtensionTaskType.PROCESSEXTENSIONS;

    private EasyExtensionService easyExtensionService;

    private EasyEventService easyEventService;

    private EasyEventProcessor easyEventProcessor;

    private EasyLogger easyLogger;

    private ModelService modelService;

    private long timeoutSeconds = 1800;

    private long pollIntervalMillis = 500;

    @Override
    public void process(final EasyLocalEventModel localEvent) {
        easyLogger.logStart(localEvent, TASK);
        try {
            final List<String> problems = this.processExtensions(localEvent);
            if (!problems.isEmpty()) {
                // Only at the end, because the event has failed from now on, and the repository is not locked any more
                easyLogger.logError(localEvent, TASK, new EasyCoreException(String.join(" ", problems)));
            }
        } catch (final RuntimeException exception) {
            LOG.error("Error occurred while processing event '{}'!", localEvent.getCode(), exception);
            easyLogger.logError(localEvent, TASK, exception);
        } finally {
            easyLogger.logEnd(localEvent, TASK);
        }
    }

    private List<String> processExtensions(final EasyLocalEventModel localEvent) {
        final EasyEventModel repositoryEvent = localEvent.getGlobalEvent();
        final EasyEventTypeEnum type = EasyRepositoryOperations.TYPES.get(repositoryEvent.getType());
        final List<String> planned = ListUtils.emptyIfNull(repositoryEvent.getPlannedExtensions());
        if (planned.isEmpty()) {
            easyLogger.logMessage(localEvent, TASK, "There is no extension to process.");
        }

        final List<String> problems = new ArrayList<>();
        final List<EasyExtensionModel> done = new ArrayList<>();
        final List<EasyExtensionModel> notDone = new ArrayList<>();
        for (final String extensionId : planned) {
            final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryEvent.getRepository().getCode(), extensionId);
            final Optional<String> problem = this.findBlocker(extension, type, notDone)
                    .map(blocker -> String.format("Extension '%s' is left out because of '%s'.", extensionId, blocker.getId()))
                    .or(() -> this.processExtension(localEvent, extension, type));
            if (problem.isPresent()) {
                notDone.add(extension);
                problems.add(problem.get());
                easyLogger.logMessage(localEvent, TASK, problem.get());
            } else {
                done.add(extension);
            }
        }
        if (type == EasyEventTypeEnum.INSTALL_EXTENSION) {
            problems.addAll(this.reloadDependents(localEvent, done, notDone));
        }
        return problems;
    }

    /**
     * An extension can't be installed without the ones that it requires, and not be uninstalled before the ones that require it.
     * A reload changes no versions, so it is tried for all.
     */
    private Optional<EasyExtensionModel> findBlocker(final EasyExtensionModel extension, final EasyEventTypeEnum type, final List<EasyExtensionModel> notDone) {
        return switch (type) {
            case INSTALL_EXTENSION -> notDone.stream().filter(other -> EasyDependencies.requires(extension, other)).findFirst();
            case UNINSTALL_EXTENSION -> notDone.stream().filter(other -> EasyDependencies.requires(other, extension)).findFirst();
            default -> Optional.empty();
        };
    }

    /**
     * The new version of an extension has not reloaded the extensions that were to be updated later. If their update has failed, the old
     * version stays installed and needs the reload.
     */
    private List<String> reloadDependents(final EasyLocalEventModel localEvent, final List<EasyExtensionModel> done, final List<EasyExtensionModel> notDone) {
        final List<String> problems = new ArrayList<>();
        for (final EasyExtensionModel extension : notDone) {
            modelService.refresh(extension);
            if (BooleanUtils.isTrue(extension.getInstalled()) && done.stream().anyMatch(other -> easyExtensionService.getInstalledDependents(other).contains(extension))) {
                this.processExtension(localEvent, extension, EasyEventTypeEnum.REINSTALL_EXTENSION).ifPresent(problems::add);
            }
        }
        return problems;
    }

    /**
     * @return the problem, or empty if all nodes are done
     */
    private Optional<String> processExtension(final EasyLocalEventModel localEvent, final EasyExtensionModel extension, final EasyEventTypeEnum type) {
        final EasyEventModel event;
        try {
            event = easyEventService.createEvent(extension, type, localEvent.getGlobalEvent());
        } catch (final RuntimeException exception) {
            LOG.error("Failed to create the event for easy extension '{}'", extension.getId(), exception);
            return Optional.of(String.format("Extension '%s' has failed: %s", extension.getId(), exception.getMessage()));
        }
        easyLogger.logMessage(localEvent, TASK, String.format("Started event '%s' of type '%s' for extension '%s'.", event.getCode(), type.getCode(), extension.getId()));
        try {
            easyEventProcessor.processSynchronously(event);
        } catch (final RuntimeException | LinkageError exception) {
            LOG.error("Failed to process event '{}' for easy extension '{}'", event.getCode(), extension.getId(), exception);
            return Optional.of(String.format("Extension '%s' has failed, see event '%s': %s", extension.getId(), event.getCode(), exception.getMessage()));
        }
        final EasyEventStatusType status = this.waitForAllNodes(event);
        easyLogger.logMessage(localEvent, TASK, String.format("Event '%s' for extension '%s' has the status '%s'.", event.getCode(), extension.getId(), status.getCode()));
        return switch (status) {
            case SUCCESS, WARNING -> Optional.empty();
            case FAILED -> Optional.of(String.format("Extension '%s' has failed, see event '%s'.", extension.getId(), event.getCode()));
            default -> Optional.of(String.format("Extension '%s' is not done after %d seconds, see event '%s'.", extension.getId(), timeoutSeconds, event.getCode()));
        };
    }

    /**
     * The next extension can need this one on every node.
     */
    private EasyEventStatusType waitForAllNodes(final EasyEventModel event) {
        final long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds);
        EasyEventStatusType status = this.getCurrentStatus(event);
        try {
            while (status == EasyEventStatusType.RUNNING && System.nanoTime() < end) {
                Thread.sleep(pollIntervalMillis);
                status = this.getCurrentStatus(event);
            }
        } catch (final InterruptedException exception) {
            LOG.warn("Interrupted while waiting for event '{}'", event.getCode());
            Thread.currentThread().interrupt();
        }
        return status;
    }

    private EasyEventStatusType getCurrentStatus(final EasyEventModel event) {
        modelService.refresh(event);
        for (final EasyLocalEventModel localEvent : CollectionUtils.emptyIfNull(event.getLocalEvents())) {
            modelService.refresh(localEvent);
            CollectionUtils.emptyIfNull(localEvent.getTasks()).forEach(modelService::refresh);
        }
        return event.getStatus();
    }

    public void setEasyExtensionService(final EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyEventProcessor(final EasyEventProcessor easyEventProcessor) {
        this.easyEventProcessor = easyEventProcessor;
    }

    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setTimeoutSeconds(final long timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public void setPollIntervalMillis(final long pollIntervalMillis) {
        this.pollIntervalMillis = pollIntervalMillis;
    }

}
