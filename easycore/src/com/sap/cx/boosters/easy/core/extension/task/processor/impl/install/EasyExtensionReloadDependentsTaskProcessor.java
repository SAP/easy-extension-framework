/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to reload the installed extensions that require this extension.
 * Their classes and beans use those of this extension, which are new after an installation or a reload. Every node has its
 * own classes and beans, so every node does this for itself.
 */
public class EasyExtensionReloadDependentsTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionReloadDependentsTaskProcessor.class);

    private EasyExtensionService easyExtensionService;

    private EasyEventService easyEventService;

    private EasyEventProcessor easyEventProcessor;

    @Override
    public void processTask(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        final Set<String> laterIds = this.getLaterExtensions(task);
        final List<EasyExtensionModel> dependents = easyExtensionService.getInstalledDependents(extension).stream()
                .filter(dependent -> !(laterIds.contains(dependent.getId()) && extension.getRepository().equals(dependent.getRepository()))).toList();
        if (dependents.isEmpty()) {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("No installed extension has to be reloaded because of '%s'.", extension.getId()));
            return;
        }

        final List<String> failed = new ArrayList<>();
        for (final EasyExtensionModel dependent : dependents) {
            LOG.info("Reloading easy extension '{}', because it requires '{}'", dependent.getId(), extension.getId());
            if (this.reload(dependent)) {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Reloaded extension '%s', because it requires '%s'.", dependent.getId(), extension.getId()));
            } else {
                failed.add(dependent.getId());
            }
        }
        if (!failed.isEmpty()) {
            // This extension itself is installed, so this is not an error of its installation
            getEasyLogger().logWarning(task.getLocalEvent(), task.getType(), String.format("These extensions require '%s', but can't be reloaded: %s. See their events.", extension.getId(), String.join(", ", failed)));
            getModelService().refresh(task);
            task.setStatus(EasyEventStatusType.WARNING);
            getModelService().save(task);
        }
    }

    /**
     * In an action for all extensions of the repository, the later ones are loaded anyway when it is their turn.
     */
    private Set<String> getLaterExtensions(final EasyExtensionTaskModel task) {
        final EasyEventModel repositoryEvent = task.getLocalEvent().getGlobalEvent().getRepositoryEvent();
        if (null == repositoryEvent || CollectionUtils.isEmpty(repositoryEvent.getPlannedExtensions())) {
            return Set.of();
        }
        final List<String> planned = repositoryEvent.getPlannedExtensions();
        return Set.copyOf(planned.subList(planned.indexOf(getExtension(task).getId()) + 1, planned.size()));
    }

    /**
     * The event of a startup reloads the extension on this node only.
     */
    private boolean reload(final EasyExtensionModel dependent) {
        try {
            final List<EasyEventModel> events = easyEventService.createStartupEvents(List.of(dependent));
            for (final EasyEventModel event : events) {
                easyEventProcessor.processSynchronously(event);
                // A failed task does not throw, it is only visible in the status
                getModelService().refresh(event);
                if (event.getStatus() != EasyEventStatusType.SUCCESS && event.getStatus() != EasyEventStatusType.WARNING) {
                    return false;
                }
            }
            return !events.isEmpty();
        } catch (final RuntimeException exception) {
            LOG.error("Failed to reload easy extension '{}'", dependent.getId(), exception);
            return false;
        }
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

}
