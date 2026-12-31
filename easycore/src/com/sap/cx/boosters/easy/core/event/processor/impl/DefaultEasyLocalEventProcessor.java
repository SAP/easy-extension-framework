package com.sap.cx.boosters.easy.core.event.processor.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.validation.EasyEventValidator;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.install.AbstractEasyExtensionGroovyTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.scheduler.EasyExtensionTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProcessor;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easy.core.spring.beans.ExtensionBeansHandler;
import de.hybris.platform.servicelayer.model.ModelService;
import jakarta.validation.ValidationException;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DefaultEasyLocalEventProcessor implements EasyLocalEventProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyLocalEventProcessor.class);

    private EasyRepositoryService easyRepositoryService;

    private EasyExtensionTaskScheduler easyExtensionTaskScheduler;

    private ModelService modelService;

    private Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors;

    private List<AbstractEasyExtensionGroovyTaskProcessor> groovyTaskProcessors = List.of();

    private List<ExtensionBeansHandler> extensionBeansHandlers = List.of();

    private EasyEventValidator easyExtensionEventValidator;

    private EasyEventValidator easyRepositoryEventValidator;

    private EasyEventValidator easyExtensionContentEventValidator;

    private EasyRepositoryOperationProcessor easyRepositoryOperationProcessor;

    /**
     * @param event the local event
     */
    @Override
    public void process(final EasyLocalEventModel event) throws EasyCoreException {

        if (EasyRepositoryOperations.isRepositoryOperation(event.getGlobalEvent().getType())) {
            // The events of the extensions are validated one by one
            easyRepositoryOperationProcessor.process(event);
            return;
        }
        this.validateEvent(event);
        try {
            if (event.getGlobalEvent().getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
                easyRepositoryService.updateRepository(event.getGlobalEvent().getRepository(), event, true);
            } else if (List.of(EasyEventTypeEnum.INSTALL_EXTENSION, EasyEventTypeEnum.REINSTALL_EXTENSION,
                    EasyEventTypeEnum.UNINSTALL_EXTENSION).contains(event.getGlobalEvent().getType())) {

                final boolean uninstall = event.getGlobalEvent().getType() == EasyEventTypeEnum.UNINSTALL_EXTENSION;
                if (!uninstall) {
                    // Before the first task, because the tasks for the models and for the beans share their classes
                    this.evictGroovyCaches(event);
                }
                easyExtensionTaskScheduler.schedule(event);
                modelService.refresh(event);
                final Collection<EasyExtensionTaskModel> tasks = event.getTasks();
                if (CollectionUtils.isNotEmpty(tasks)) {
                    boolean taskFailed = false;
                    final Deque<EasyExtensionTaskModel> startedTasks = new ArrayDeque<>();
                    for (final EasyExtensionTaskModel task : tasks) {
                        if (taskFailed) {
                            LOG.warn("Skipping task type '{}' because a prior task already failed — aborting pipeline.", task.getType());
                            continue;
                        }
                        final List<EasyExtensionTaskProcessor> processors = easyExtensionTaskProcessors.get(task.getType());
                        if (processors == null) {
                            LOG.error("No task processors registered for task type '{}' — skipping task.", task.getType());
                            continue;
                        }
                        startedTasks.push(task);
                        for (final EasyExtensionTaskProcessor processor : processors) {
                            processor.process(task);
                            modelService.refresh(task);
                            if (task.getStatus() == EasyEventStatusType.FAILED) {
                                LOG.warn("Task type '{}' failed after processor '{}' — skipping remaining processors.",
                                        task.getType(), processor.getClass().getSimpleName());
                                taskFailed = true;
                                break;
                            }
                        }
                    }
                    if (taskFailed && event.getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
                        startedTasks.forEach(this::undo);
                    }
                }
                if (uninstall) {
                    this.unloadBeans(event);
                    this.evictGroovyCaches(event);
                }

            } else {
                LOG.error("Cannot recognize the Easy Extension Event '{}'", event);
                throw new UnsupportedOperationException("Unknown event");
            }
        } catch (UnsupportedOperationException | ValidationException exception) {
            // Rethrow domain/validation exceptions without wrapping so callers can handle them specifically
            throw exception;
        } catch (Exception exception) {
            throw new EasyCoreException("Failed to process local event.", exception);
        }
    }

    private void undo(final EasyExtensionTaskModel task) {
        for (final EasyExtensionTaskProcessor processor : easyExtensionTaskProcessors.get(task.getType())) {
            try {
                processor.undo(task);
            } catch (final RuntimeException exception) {
                // The installation has failed already, its own error is the one to show
                LOG.error("Could not undo task type '{}' of the failed installation.", task.getType(), exception);
            }
        }
    }

    /**
     * Every node has its own classes, so this is not part of a task that only runs on the master node.
     */
    private void evictGroovyCaches(final EasyLocalEventModel event) {
        final String extensionId = event.getGlobalEvent().getExtension().getId();
        groovyTaskProcessors.forEach(processor -> processor.evictCacheForExtension(extensionId));
    }

    /**
     * Every node has its own beans. If a task has failed, then the extension is still installed and keeps them.
     */
    private void unloadBeans(final EasyLocalEventModel event) {
        final boolean failed = CollectionUtils.emptyIfNull(event.getTasks()).stream().anyMatch(task -> task.getStatus() == EasyEventStatusType.FAILED);
        if (!failed) {
            final String extensionId = event.getGlobalEvent().getExtension().getId();
            extensionBeansHandlers.forEach(handler -> handler.unload(extensionId));
        }
    }

    private void validateEvent(final EasyLocalEventModel localEvent) {
        final EasyEventModel event = localEvent.getGlobalEvent();
        if (event.getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
            easyRepositoryEventValidator.validate(event);
        } else {
            easyExtensionEventValidator.validate(event);
            if (isMasterNode(localEvent)) {
                // If this fails, the other nodes do not get the event
                easyExtensionContentEventValidator.validate(event);
            }
        }
    }

    private static boolean isMasterNode(final EasyLocalEventModel localEvent) {
        final String masterNodeType = localEvent.getGlobalEvent().getMasterNodeType();
        // Without a cluster there is only one node, also during an initialization, where it has another type
        return EasyCoreConstants.LOCAL.equals(masterNodeType) || Objects.equals(localEvent.getNodeType(), masterNodeType);
    }

    public void setEasyExtensionTaskScheduler(final EasyExtensionTaskScheduler easyExtensionTaskScheduler) {
        this.easyExtensionTaskScheduler = easyExtensionTaskScheduler;
    }

    public void setEasyRepositoryService(final EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyExtensionTaskProcessors(final Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> easyExtensionTaskProcessors) {
        this.easyExtensionTaskProcessors = easyExtensionTaskProcessors;
    }

    public void setGroovyTaskProcessors(final List<AbstractEasyExtensionGroovyTaskProcessor> groovyTaskProcessors) {
        this.groovyTaskProcessors = groovyTaskProcessors;
    }

    public void setExtensionBeansHandlers(final List<ExtensionBeansHandler> extensionBeansHandlers) {
        this.extensionBeansHandlers = extensionBeansHandlers;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyExtensionEventValidator(final EasyEventValidator easyExtensionEventValidator) {
        this.easyExtensionEventValidator = easyExtensionEventValidator;
    }

    public void setEasyExtensionContentEventValidator(final EasyEventValidator easyExtensionContentEventValidator) {
        this.easyExtensionContentEventValidator = easyExtensionContentEventValidator;
    }

    public void setEasyRepositoryOperationProcessor(final EasyRepositoryOperationProcessor easyRepositoryOperationProcessor) {
        this.easyRepositoryOperationProcessor = easyRepositoryOperationProcessor;
    }

    public void setEasyRepositoryEventValidator(final EasyEventValidator easyRepositoryEventValidator) {
        this.easyRepositoryEventValidator = easyRepositoryEventValidator;
    }
}
