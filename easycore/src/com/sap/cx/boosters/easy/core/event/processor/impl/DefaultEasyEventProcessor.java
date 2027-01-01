package com.sap.cx.boosters.easy.core.event.processor.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class DefaultEasyEventProcessor implements EasyEventProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyEventProcessor.class);

    private ClusterService clusterService;

    private EventService eventService;

    private EasyEventTaskScheduler easyEventTaskScheduler;

    private EasyEventService easyEventService;

    private EasyLocalEventService easyLocalEventService;

    private EasyLocalEventProcessor easyLocalEventProcessor;

    private EasyLogger easyLogger;

    private ModelService modelService;

    /**
     * processes an easy event locally or in a cluster (if cluster is enabled)
     *
     * @param event the easy event to process
     */
    @Override
    public void process(final EasyEventModel event) {
        validateParameterNotNull(event, "event can not be null");
        if (clusterService.isClusteringEnabled()) {
            this.scheduleForClusterProcessing(event);
        } else {
            this.publishLocally(event);
        }
    }

    /**
     * processes an easy event synchronously on local server and publish to cluster (if cluster is enabled)
     *
     * @param event the easy event to process
     * @throws EasySystemException if the update of a repository has failed, with the reason as its message
     */
    @Override
    public void processSynchronously(EasyEventModel event) {
        validateParameterNotNull(event, "event can not be null");
        event = easyEventService.updateMasterNodeInfo(event);
        final EasyLocalEventModel localEvent = easyLocalEventService.createEvent(event);
        boolean processingSucceeded = false;
        try {
            easyLocalEventProcessor.process(localEvent);
            processingSucceeded = true;
        } catch (ValidationException exception) {
            this.logError(localEvent, EasyExtensionTaskType.VALIDATION, exception);
            throw exception;
        } catch (Exception exception) {
            LOG.error("Error occurred while processing event!", exception);
            this.logError(localEvent, EasyExtensionTaskType.GENERIC, exception);
            if (event.getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
                // The caller waits for the update, so it must not take the end of this method for a success.
                // The processor of the local event wraps each error, so the reason is in the cause.
                final Throwable reason = null == exception.getCause() ? exception : exception.getCause();
                throw new EasySystemException(reason.getMessage(), exception);
            }
        }
        if (processingSucceeded && !BooleanUtils.isTrue(event.getStartup()) && clusterService.isClusteringEnabled()) {
            this.publishOnRemainingNodes(event);
        }
    }

    private void logError(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final Throwable exception) {
        if (null != localEvent.getCode()) {
            easyLogger.logStart(localEvent, taskType);
            easyLogger.logError(localEvent, taskType, exception);
            easyLogger.logEnd(localEvent, taskType);
        }
    }

    /**
     * processes an easy event in a cluster. This schedules a task for easy event that to be executed first on a
     * dedicated cluster node as configured via {@link EasyEventTaskScheduler}
     *
     * @param event the easy event to process
     */
    @Override
    public void scheduleForClusterProcessing(final EasyEventModel event) {
        LOG.debug("Scheduling event '{}' to process in cluster.", event.getCode());
        easyEventTaskScheduler.schedule(event);
        LOG.debug("Scheduled event '{}' to process in cluster.", event.getCode());

    }

    /**
     * processes an easy event locally. There is no task scheduled while processing locally.
     *
     * @param event the easy event to process
     */
    @Override
    public void publishLocally(final EasyEventModel event) {
        LOG.debug("Processing event '{}' to process locally in asynchronous mode.", event.getCode());
        final EasyExtensionEvent easyExtensionEvent = this.createEasyExtensionEvent(event.getCode(), true);
        eventService.publishEvent(easyExtensionEvent);
        LOG.debug("Event '{}' submitted to process locally in asynchronous mode.", event.getCode());
    }

    /**
     * processes an easy event locally. There is no task scheduled while processing locally.
     *
     * @param easyEvent the easy event to process
     */
    @Override
    public void publishOnRemainingNodes(final EasyEventModel easyEvent) {
        if (EasyRepositoryOperations.isRepositoryOperation(easyEvent.getType())) {
            LOG.debug("Event '{}' runs on the master node only. The events of its extensions are published one by one.", easyEvent.getCode());
            return;
        }
        if (this.isFailedInstallation(easyEvent)) {
            LOG.warn("Event '{}' is not published on the remaining nodes, because the installation has failed on this node.", easyEvent.getCode());
            return;
        }
        LOG.info("Publishing event '{}' to process on remaining nodes.", easyEvent.getCode());
        final EasyExtensionEvent easyExtensionEvent = this.createEasyExtensionEvent(easyEvent.getCode(), false);
        eventService.publishEvent(easyExtensionEvent);
        LOG.info("Published event '{}' to process on remaining nodes.", easyEvent.getCode());
    }

    /**
     * The other nodes would create the types again that this node has just undone, or load beans of an extension that is not installed.
     */
    private boolean isFailedInstallation(final EasyEventModel event) {
        if (event.getType() != EasyEventTypeEnum.INSTALL_EXTENSION) {
            return false;
        }
        // The event can have been read before its local event was created
        modelService.refresh(event);
        return event.getStatus() == EasyEventStatusType.FAILED;
    }

    protected EasyExtensionEvent createEasyExtensionEvent(final String eventId, final boolean forLocalProcessing) {
        final EasyExtensionEvent easyExtensionEvent = new EasyExtensionEvent();
        easyExtensionEvent.setEventId(eventId);
        easyExtensionEvent.setLocalNodeOnly(forLocalProcessing);
        return easyExtensionEvent;
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setEventService(final EventService eventService) {
        this.eventService = eventService;
    }

    public void setEasyEventTaskScheduler(final EasyEventTaskScheduler easyEventTaskScheduler) {
        this.easyEventTaskScheduler = easyEventTaskScheduler;
    }

    public void setEasyLocalEventProcessor(final EasyLocalEventProcessor easyLocalEventProcessor) {
        this.easyLocalEventProcessor = easyLocalEventProcessor;
    }

    public void setEasyLocalEventService(final EasyLocalEventService easyLocalEventService) {
        this.easyLocalEventService = easyLocalEventService;
    }

    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}
