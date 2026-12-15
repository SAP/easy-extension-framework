package com.sap.cx.boosters.easy.core.event.processor.impl;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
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

    /**
     * processes an easy event locally or in a cluster (if cluster is enabled)
     *
     * @param event the easy event to process
     */
    @Override
    public void process(EasyEventModel event) {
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
     */
    @Override
    public void processSynchronously(EasyEventModel event) {
        validateParameterNotNull(event, "event can not be null");
        event = easyEventService.updateMasterNodeInfo(event);
        EasyLocalEventModel localEvent = easyLocalEventService.createEvent(event);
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
        }
        if (processingSucceeded && !BooleanUtils.isTrue(event.getStartup()) && clusterService.isClusteringEnabled()) {
            this.publishOnRemainingNodes(event);
        }
    }

    private void logError(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, Throwable exception) {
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
    public void scheduleForClusterProcessing(EasyEventModel event) {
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
    public void publishLocally(EasyEventModel event) {
        LOG.debug("Processing event '{}' to process locally in asynchronous mode.", event.getCode());
        EasyExtensionEvent easyExtensionEvent = this.createEasyExtensionEvent(event.getCode(), true);
        eventService.publishEvent(easyExtensionEvent);
        LOG.debug("Event '{}' submitted to process locally in asynchronous mode.", event.getCode());
    }

    /**
     * processes an easy event locally. There is no task scheduled while processing locally.
     *
     * @param easyEvent the easy event to process
     */
    @Override
    public void publishOnRemainingNodes(EasyEventModel easyEvent) {
        LOG.info("Publishing event '{}' to process on remaining nodes.", easyEvent.getCode());
        EasyExtensionEvent easyExtensionEvent = this.createEasyExtensionEvent(easyEvent.getCode(), false);
        eventService.publishEvent(easyExtensionEvent);
        LOG.info("Published event '{}' to process on remaining nodes.", easyEvent.getCode());
    }

    protected EasyExtensionEvent createEasyExtensionEvent(String eventId, boolean forLocalProcessing) {
        EasyExtensionEvent easyExtensionEvent = new EasyExtensionEvent();
        easyExtensionEvent.setEventId(eventId);
        easyExtensionEvent.setLocalNodeOnly(forLocalProcessing);
        return easyExtensionEvent;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }

    public void setEasyEventTaskScheduler(EasyEventTaskScheduler easyEventTaskScheduler) {
        this.easyEventTaskScheduler = easyEventTaskScheduler;
    }

    public void setEasyLocalEventProcessor(EasyLocalEventProcessor easyLocalEventProcessor) {
        this.easyLocalEventProcessor = easyLocalEventProcessor;
    }

    public void setEasyLocalEventService(EasyLocalEventService easyLocalEventService) {
        this.easyLocalEventService = easyLocalEventService;
    }

    public void setEasyLogger(EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setEasyEventService(EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}
