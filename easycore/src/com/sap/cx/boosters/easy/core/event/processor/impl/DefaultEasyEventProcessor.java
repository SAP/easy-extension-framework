package com.sap.cx.boosters.easy.core.event.processor.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.processor.EasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class DefaultEasyEventProcessor implements EasyEventProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyEventProcessor.class);

    private ClusterService clusterService;

    private EventService eventService;

    private EasyEventTaskScheduler easyEventTaskScheduler;

    private EasyLocalEventService easyLocalEventService;

    private EasyLocalEventProcessor easyLocalEventProcessor;

    private EasyEventLogger easyEventLogger;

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
        EasyLocalEventModel localEvent = easyLocalEventService.createEvent(event);
        try {
            easyLocalEventProcessor.process(localEvent);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while processing event!", exception);
            if (null != localEvent.getCode()) {
                easyEventLogger.logStart(localEvent.getCode(), EasyEventTask.GENERIC);
                easyEventLogger.logError(localEvent.getCode(), EasyEventTask.GENERIC, exception);
            }
        }
        if (clusterService.isClusteringEnabled()) {
            this.publishOnRemainingNodes(event);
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
     * @param easyEvent the easy event to process
     */
    @Override
    public void publishLocally(EasyEventModel easyEvent) {
        LOG.debug("Processing event '{}' to process locally in asynchronous mode.", easyEvent.getCode());
        EasyExtensionEvent easyExtensionEvent = this.createEasyExtensionEvent(easyEvent.getCode(), true);
        eventService.publishEvent(easyExtensionEvent);
        LOG.debug("Event '{}' submitted to process locally in asynchronous mode.", easyEvent.getCode());
    }

    /**
     * processes an easy event locally. There is no task scheduled while processing locally.
     *
     * @param easyEvent the easy event to process
     */
    @Override
    public void publishOnRemainingNodes(EasyEventModel easyEvent) {
        LOG.debug("Processing event '{}' to process locally in asynchronous mode.", easyEvent.getCode());
        EasyExtensionEvent easyExtensionEvent = this.createEasyExtensionEvent(easyEvent.getCode(), false);
        eventService.publishEvent(easyExtensionEvent);
        LOG.debug("Event '{}' submitted to process locally in asynchronous mode.", easyEvent.getCode());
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

    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }
}
